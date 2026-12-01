#!/usr/bin/env bash
# Smoke tras desplegar (guía de tests, «Smoke»): ¿el despliegue está vivo? No inicia sesión, no
# escribe datos y no prueba lógica de negocio. Las comprobaciones se reintentan cada 10 segundos
# durante 5 minutos como máximo en total, porque Render duerme los servicios gratuitos y el primer
# arranque puede tardar cerca de un minuto. Agotado ese tiempo, las que quedan se intentan una vez.
#
# Uso:     ./scripts/smoke.sh <web> <api> <entorno>
# Ejemplo: ./scripts/smoke.sh http://localhost:4000 http://localhost:8080 dev
# En Windows, desde Git Bash. SMOKE_TIMEOUT (segundos) y SMOKE_INTERVAL cambian la espera.

set -uo pipefail

if [ "$#" -ne 3 ]; then
  echo "Uso: $0 <web> <api> <entorno: dev, staging o prod>" >&2
  exit 2
fi

WEB="${1%/}"
API="${2%/}"
ENVIRONMENT="$3"
TIMEOUT="${SMOKE_TIMEOUT:-300}"
INTERVAL="${SMOKE_INTERVAL:-10}"

case "$ENVIRONMENT" in
  dev | staging | prod) ;;
  *)
    echo "El entorno tiene que ser dev, staging o prod, y es «$ENVIRONMENT»" >&2
    exit 2
    ;;
esac

DEADLINE=$(($(date +%s) + TIMEOUT))
BODY="$(mktemp)"
HOME_HTML="$(mktemp)"
trap 'rm -f "$BODY" "$HOME_HTML"' EXIT
FAILED=0

# Pide la URL y guarda el cuerpo en $BODY; devuelve el código HTTP (000 si no hay conexión)
fetch() {
  curl -sS -L -o "$BODY" -w '%{http_code}' --max-time 30 "$1" 2>/dev/null || true
}

# check <número> <descripción> <url> <condición sobre $BODY>: reintenta hasta que la URL da 200 y la
# condición se cumple, o hasta agotar el tiempo de todo el smoke
check() {
  local number="$1" description="$2" url="$3" condition="$4"
  local status
  while true; do
    status="$(fetch "$url")"
    if [ "$status" = "200" ] && eval "$condition"; then
      echo "✔ $number. $description"
      return 0
    fi
    if [ "$(date +%s)" -ge "$DEADLINE" ]; then
      if [ "$status" = "000" ]; then
        echo "✘ $number. $description: $url no responde (¿está arrancado?)" >&2
      else
        echo "✘ $number. $description: $url respondió $status" >&2
      fi
      head -c 300 "$BODY" >&2 2>/dev/null
      echo >&2
      FAILED=1
      return 1
    fi
    echo "  … $number. $url respondió $status; reintento en $INTERVAL s"
    sleep "$INTERVAL"
  done
}

echo "Smoke de $ENVIRONMENT: web $WEB, API $API"

check 1 "La API está viva y llega a la base de datos" "$API/actuator/health" \
  "grep -q '\"status\":\"UP\"' \"\$BODY\""

HOME_OK=0
check 2 "La portada se renderiza en el servidor (trae su <h1>)" "$WEB/" \
  "grep -qi '<h1' \"\$BODY\"" && HOME_OK=1
cp "$BODY" "$HOME_HTML"

check 3 "El proxy del SSR llega a la API y la API a la base (GET /api/v1/teams)" \
  "$WEB/api/v1/teams" "head -c 1 \"\$BODY\" | grep -q '\\['"

# Sobre el HTML de la portada que descargó la comprobación 2
if [ "$HOME_OK" -eq 0 ]; then
  echo "✘ 4. No se puede comprobar el noindex: no hay portada (comprobación 2)" >&2
  FAILED=1
elif [ "$ENVIRONMENT" = "prod" ]; then
  if grep -qi 'noindex' "$HOME_HTML"; then
    echo "✘ 4. La portada de producción no puede llevar noindex: no saldría en los buscadores" >&2
    FAILED=1
  else
    echo "✔ 4. La portada de producción no lleva noindex"
  fi
elif grep -qi 'noindex' "$HOME_HTML"; then
  echo "✔ 4. La portada de $ENVIRONMENT lleva noindex: no sale en los buscadores"
else
  echo "✘ 4. La portada de $ENVIRONMENT tiene que llevar noindex (APP_ENV mal puesto)" >&2
  FAILED=1
fi

if [ "$FAILED" -ne 0 ]; then
  echo "Smoke de $ENVIRONMENT: FALLA" >&2
  exit 1
fi
echo "Smoke de $ENVIRONMENT: todo bien"
