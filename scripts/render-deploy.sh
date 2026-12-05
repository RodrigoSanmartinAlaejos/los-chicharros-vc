#!/usr/bin/env bash
# Despliega un commit en un servicio de Render y espera a que quede en marcha (#95).
#
# Llama al deploy hook con ?ref=<commit> (Render despliega ese commit y no el último de la rama) y
# después pregunta a la API de Render por ese despliegue hasta que está «live». Sale con error si
# el despliegue falla, se cancela o tarda más de RENDER_DEPLOY_TIMEOUT segundos (20 minutos por
# defecto: la imagen de la API tarda varios en construirse).
#
# Uso:  RENDER_DEPLOY_HOOK=<url del hook> RENDER_API_KEY=<clave> ./scripts/render-deploy.sh <nombre> <commit>
# Los dos secretos van por variables de entorno, nunca como argumentos ni en el log.

set -euo pipefail

if [ "$#" -ne 2 ]; then
  echo "Uso: $0 <nombre del servicio, para el log> <commit>" >&2
  exit 2
fi

NAME="$1"
COMMIT="$2"
TIMEOUT="${RENDER_DEPLOY_TIMEOUT:-1200}"
INTERVAL="${RENDER_DEPLOY_INTERVAL:-15}"

if [ -z "${RENDER_DEPLOY_HOOK:-}" ] || [ -z "${RENDER_API_KEY:-}" ]; then
  echo "Faltan RENDER_DEPLOY_HOOK o RENDER_API_KEY" >&2
  exit 2
fi
if ! [[ "$COMMIT" =~ ^[0-9a-f]{40}$ ]]; then
  echo "El commit tiene que ser un SHA completo, y es «$COMMIT»" >&2
  exit 2
fi

# El id del servicio está en la URL del hook: https://api.render.com/deploy/srv-xxxx?key=...
SERVICE=$(sed -nE 's#^https://api\.render\.com/deploy/(srv-[a-z0-9]+)\?.*#\1#p' <<<"$RENDER_DEPLOY_HOOK")
if [ -z "$SERVICE" ]; then
  echo "La URL del deploy hook de $NAME no tiene la forma https://api.render.com/deploy/srv-…?key=…" >&2
  exit 2
fi

echo "$NAME: despliegue de $COMMIT pedido a Render"
RESPONSE=$(curl -fsS -X POST "${RENDER_DEPLOY_HOOK}&ref=${COMMIT}") || {
  echo "::error::$NAME: el deploy hook no aceptó el despliegue (¿URL regenerada o commit que no está en el repositorio?)"
  exit 1
}
DEPLOY=$(python3 -c 'import json,sys; print((json.load(sys.stdin).get("deploy") or {}).get("id",""))' <<<"$RESPONSE" 2>/dev/null || true)
if [ -z "$DEPLOY" ]; then
  # Render responde 202 sin id si ya hay otro despliegue en curso en ese servicio
  echo "::error::$NAME: Render no creó el despliegue (¿había otro en curso?); espera a que acabe y repite"
  exit 1
fi
echo "$NAME: despliegue $DEPLOY creado; esperando a que esté en marcha"

deadline=$((SECONDS + TIMEOUT))
while :; do
  STATUS=$(curl -fsS -H "Authorization: Bearer ${RENDER_API_KEY}" -H "Accept: application/json" \
    "https://api.render.com/v1/services/${SERVICE}/deploys/${DEPLOY}" |
    python3 -c 'import json,sys; print(json.load(sys.stdin).get("status",""))') || STATUS="sin respuesta"
  case "$STATUS" in
    live)
      echo "$NAME: en marcha con $COMMIT"
      exit 0
      ;;
    build_failed | update_failed | pre_deploy_failed | canceled | deactivated)
      echo "::error::$NAME: el despliegue $DEPLOY terminó en «$STATUS» (detalles en el panel de Render)"
      exit 1
      ;;
  esac
  if [ "$SECONDS" -ge "$deadline" ]; then
    echo "::error::$NAME: el despliegue $DEPLOY sigue en «$STATUS» tras $TIMEOUT segundos"
    exit 1
  fi
  echo "$NAME: $STATUS"
  sleep "$INTERVAL"
done
