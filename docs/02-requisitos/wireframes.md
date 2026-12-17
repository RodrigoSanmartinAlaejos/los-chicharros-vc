# Wireframes y guía visual

Última revisión: 2026-12-14.

Bocetos de las pantallas clave de las fases 1, 2 y 3 y la tipografía de la web. Es el entregable del paso 11 de la planificación de cada fase. Los colores son los de la [paleta Atlántico y arena](paleta-colores.md) y los textos y datos son de ejemplo ([ficha del club](../01-vision/club.md)). Son bocetos de alta fidelidad hechos en HTML con los colores y las fuentes reales: muestran la estructura y la jerarquía, pero el diseño final se ajusta al programar cada pantalla.

Las pantallas públicas se dibujan en móvil (390 px), porque la web se diseña de móvil a escritorio; el panel de gestión, en escritorio (1280 px), porque es donde más se trabaja con él, y también en móvil.

## Web pública (móvil)

### Portada (H01)

Noticia destacada, próximos partidos, últimos resultados y más noticias.

<img src="../assets/wireframes/01-portada.png" width="320" alt="Boceto: portada">

### Listado de noticias (H02)

Filtro por tipo y paginación.

<img src="../assets/wireframes/02-noticias.png" width="320" alt="Boceto: listado de noticias">

### Detalle de noticia (H03)

Imagen, cuerpo con formato y botón para compartir.

<img src="../assets/wireframes/03-noticia.png" width="320" alt="Boceto: detalle de noticia">

### Ficha de equipo (H04)

Entrenadores y plantilla con dorsal; avatar genérico sin consentimiento de imagen.

<img src="../assets/wireframes/04-equipo.png" width="320" alt="Boceto: ficha de equipo">

### Calendario (H05)

Filtros de equipo y pabellón, agrupado por día; el partido aplazado va marcado.

<img src="../assets/wireframes/05-calendario.png" width="320" alt="Boceto: calendario">

### Clasificación (H06)

El club resaltado, el criterio de desempate y los resultados por jornada.

<img src="../assets/wireframes/06-clasificacion.png" width="320" alt="Boceto: clasificación">

## Panel de gestión

### Login (móvil) (H09, H11)

Un solo mensaje de error para cualquier fallo.

<img src="../assets/wireframes/07-login.png" width="320" alt="Boceto: login (móvil)">

### Listado de noticias del panel (H12)

Estado, destacada y acciones.

<img src="../assets/wireframes/08-panel-noticias.png" width="720" alt="Boceto: listado de noticias del panel">

### Editor de noticia (H12, H13, H14)

Formulario, imagen, Markdown con vista previa y borrador guardado en el navegador.

<img src="../assets/wireframes/09-panel-editor.png" width="720" alt="Boceto: editor de noticia">

### Panel en el móvil (H12)

En el móvil, el menú lateral se convierte en un menú desplegable desde el botón de la cabecera, con el mismo bloque de sesión y el botón «Cerrar sesión» abajo. Los listados del panel pasan de tabla a tarjetas.

<img src="../assets/wireframes/10-panel-movil.png" width="640" alt="Boceto: panel en el móvil, listado de noticias y menú desplegado">

Las demás pantallas del panel (equipos, personas, competiciones, partidos, clasificación y configuración) siguen el mismo patrón: menú lateral, listado con filtros y formulario.

## Fase 2: área privada, entrenador, usuarios y cuenta

Mismo criterio que en la fase 1: lo que usan socios, tutores y entrenadores se dibuja en móvil, porque es donde lo van a mirar, y la gestión de usuarios en escritorio. Los datos son de ejemplo.

### Mi área (H27, H30, H35)

Inicio de una socia que también es tutora: últimos avisos, próximos partidos (con qué menor juega) y sus menores. Las pestañas dependen de los roles: sin menores no sale «Mis menores» y el entrenador ve además «Mis equipos». La cabecera pública muestra «Mi área» cuando hay sesión.

<img src="../assets/wireframes/11-mi-area.png" width="320" alt="Boceto: inicio de Mi área">

### Gestionar a un menor (H32)

El tutor corrige el teléfono de contacto y da o retira el consentimiento de imagen; el resto lo cambia la coordinación.

<img src="../assets/wireframes/12-mi-menor.png" width="320" alt="Boceto: datos de un menor a cargo">

### Área de entrenador: plantilla (H33)

Plantilla con los datos privados (apellidos, edad, tutor y teléfono). El entrenador solo cambia el dorsal y la posición, en la propia fila; el dorsal ocupado da el error junto al campo.

<img src="../assets/wireframes/13-entrenador-plantilla.png" width="320" alt="Boceto: plantilla privada del entrenador">

### Publicar un aviso (H34)

Desde su equipo, el entrenador elige como destinatario uno de sus equipos o una persona de ellos; debajo, los que ha publicado, con «Borrar». En el panel, `/gestion/avisos` es igual, con todo el club como destinatario para coordinación, comunicación y administración.

<img src="../assets/wireframes/14-publicar-aviso.png" width="320" alt="Boceto: publicar un aviso">

### Mi perfil (H29, H36, H37)

Teléfono y consentimiento de imagen propios, cambio de contraseña (pide la actual) y los derechos sobre sus datos: descargar el JSON y pedir el borrado.

<img src="../assets/wireframes/15-perfil.png" width="320" alt="Boceto: perfil">

### Gestión de usuarios (H22, H26, H37)

Solo para el administrador. Lista con búsqueda, roles y estado (activa, invitación pendiente con su caducidad, desactivada), «Reenviar» en las invitaciones pendientes y el aviso de las peticiones de borrado, destacado cuando una pasa de 25 días. El menú lateral solo muestra las secciones de los roles de la cuenta (H28).

<img src="../assets/wireframes/16-panel-usuarios.png" width="720" alt="Boceto: lista de usuarios del panel">

### Alta y edición de una cuenta (H22, H26)

Persona adulta, email y roles; el rol de tutor no se marca a mano porque lo ponen las tutelas. Al lado, reenviar la invitación (anula el enlace anterior) y desactivar la cuenta (no se puede con el último administrador).

<img src="../assets/wireframes/17-panel-usuario.png" width="720" alt="Boceto: editar una cuenta">

### Pantallas de la cuenta (H23, H24)

Crear la contraseña desde la invitación, pedir la recuperación (el mismo mensaje exista o no la cuenta) y poner la contraseña nueva. Tienen el mismo diseño que el login, sin cabecera, y llevan `noindex`. El login gana el enlace «¿Has olvidado la contraseña?». Los flujos completos están en los [diagramas de la fase 2](../06-diagramas/README.md).

<img src="../assets/wireframes/18-cuenta.png" width="720" alt="Bocetos: crear contraseña, recuperar contraseña y contraseña nueva">

Las demás pantallas de la fase 2 siguen los patrones ya dibujados: los avisos de `/gestion/avisos` son un listado con filtros y un formulario, y las tutelas (H31) se añaden en la ficha de la persona de `/gestion/personas`, con el adulto, la relación (madre, padre o tutor legal) y «Quitar».

## Fase 3: resultados, convocatorias y entrenamientos

Lo que hace el entrenador en el pabellón (resultado, convocatoria, pase de lista) y lo que miran jugadores y familias se dibuja en móvil, con zonas táctiles de 44 px (RNF-51); la corrección de resultados y el historial, en el panel de escritorio. Las pestañas del equipo en el área del entrenador pasan a ser Plantilla, Partidos, Entrenamientos, Asistencia y Avisos. Los datos son de ejemplo.

### Resultado set a set (H38, H42)

El entrenador escribe los puntos de cada set de su partido; el marcador se va calculando y un set imposible da el error junto a ese set. Solo la primera vez y con el partido ya empezado.

<img src="../assets/wireframes/19-resultado-sets.png" width="320" alt="Boceto: resultado set a set">

### Clasificación con racha (H39, H52)

Se actualiza sola. Cada fila trae la racha de los 5 últimos partidos y, si hay sanción, sus puntos; dos equipos empatados en todo comparten puesto con el aviso de la federación.

<img src="../assets/wireframes/20-clasificacion-racha.png" width="320" alt="Boceto: clasificación con racha y empate">

### Corregir un resultado e incomparecencia (H40, H41)

En `/gestion/partidos`, la coordinación corrige un resultado finalizado (queda en el historial) o registra qué equipo no se presentó. El menú lateral es el de su rol (H28).

<img src="../assets/wireframes/21-panel-resultado.png" width="720" alt="Boceto: corregir resultado e incomparecencia en el panel">

### Historial de cambios (H43)

Pestaña de Configuración, solo del administrador: quién cambió qué resultado, cuándo, y el valor anterior y el nuevo. Desde cada partido se abre filtrado.

<img src="../assets/wireframes/22-panel-historial.png" width="720" alt="Boceto: historial de cambios">

### Convocar (H44)

La plantilla con casillas, la fecha límite y un buscador para añadir jugadores de otros equipos del club, que quedan marcados con su equipo.

<img src="../assets/wireframes/23-convocar.png" width="320" alt="Boceto: convocar a un partido">

### Respuestas de una convocatoria (H46)

Recuento de asisten, no asisten y pendientes, con el comentario de cada uno y el teléfono del jugador o de su tutor para avisar a quien falta.

<img src="../assets/wireframes/24-convocatoria-respuestas.png" width="320" alt="Boceto: respuestas de una convocatoria">

### Mis convocatorias, entrenamientos y asistencia (H45, H51)

Pestaña «Convocatorias» de Mi área: responder (o cambiar la respuesta hasta la fecha límite) por uno mismo o por un menor, los próximos entrenamientos con los cancelados tachados y el porcentaje de asistencia propio.

<img src="../assets/wireframes/25-mi-convocatoria.png" width="320" alt="Boceto: responder a una convocatoria en Mi área">

### Horario y entrenamientos (H47, H48)

Las franjas del horario semanal, el formulario para añadir un día y la lista de próximos entrenamientos con «Pasar lista», «Mover», «Cancelar» y «Reactivar».

<img src="../assets/wireframes/26-horario.png" width="320" alt="Boceto: horario semanal y entrenamientos">

### Pasar lista (H49)

«Asistió / Ausente» por jugador, con «Todos asistieron» para empezar; el motivo de ausencia es opcional y recuerda que no lleva datos médicos (RNF-49). El boceto aún dice «Vino / Faltó»: los textos se cambiaron al empezar el sprint 22 (decisión del usuario, 2026-12-14). Se llega desde el horario del equipo (boceto 26), en los entrenamientos de hoy y de las dos últimas semanas.

<img src="../assets/wireframes/27-pase-de-lista.png" width="320" alt="Boceto: pase de lista">

### Asistencia del equipo (H50)

Porcentaje del equipo y de cada jugador, con las convocatorias aceptadas; por debajo del 70 % se marca en ámbar, con texto además del color.

<img src="../assets/wireframes/28-asistencia.png" width="320" alt="Boceto: estadísticas de asistencia">

Las demás pantallas de la fase 3 siguen estos patrones: el coordinador y el administrador convocan y gestionan los entrenamientos de cualquier equipo desde el panel con los mismos componentes, y la página pública del equipo muestra la misma racha que la clasificación.

## Navegación

```mermaid
flowchart LR
    subgraph Web pública
        INI["Portada"] --> NOT["Noticias"] --> DET["Detalle de noticia"]
        INI --> EQ["Equipos"] --> FIC["Ficha de equipo"]
        INI --> CAL["Calendario"]
        INI --> CLA["Clasificación"]
        INI --> CLUB["Club, instalaciones y apúntate"]
        INI --> LEG["Privacidad, aviso legal y cookies"]
    end
    subgraph Cuenta
        LOG["Login"]
        INV["Invitación"] --> LOG
        REC["Recuperar contraseña"] --> NUE["Contraseña nueva"] --> LOG
    end
    subgraph Área privada
        MIA["/mi-area: inicio, avisos,<br/>mis menores, mis equipos, perfil"]
    end
    subgraph Panel de gestión
        PAN["/gestion: noticias, avisos, equipos, personas, competiciones,<br/>partidos, clasificaciones, usuarios, configuración<br/>(cada rol ve sus secciones)"]
    end
    LOG --> PAN
    LOG --> MIA
    PAN <--> MIA
    INI --> MIA
    FIC --> CAL
    FIC --> CLA
```

## Tipografía

| Uso | Fuente | Peso | Tamaño en móvil / escritorio |
| --- | --- | --- | --- |
| Título de página (`h1`) | Space Grotesk | 700 | 26 / 32 px |
| Título de sección (`h2`) | Space Grotesk | 700 | 19 / 22 px |
| Subtítulo (`h3`), marcadores y dorsales | Space Grotesk | 600-700 | 16 / 18 px |
| Texto | Inter | 400 | 15 / 16 px, interlineado 1,5 |
| Etiquetas de campo y botones | Inter | 600 | 13-14 px |
| Fechas, notas y textos de apoyo | Inter | 400 | 13 px, color `--color-text-secondary` |
| Etiquetas de tipo de noticia y cabeceras de tabla | Inter | 600 | 11 px, mayúsculas |
| Editor de Markdown | Monoespaciada del sistema | 400 | 13 px |

Reglas:

- Las fuentes se sirven desde la propia web con los paquetes `@fontsource/inter` y `@fontsource/space-grotesk`, no desde Google Fonts: así no se envían datos de los visitantes a terceros (RGPD) y no depende de otro servidor.
- Solo se cargan los pesos de la tabla, con `font-display: swap`.
- Los tamaños, como los colores, salen de variables en `src/styles/_tokens.scss`.

## Patrones de interfaz

- **Cabecera:** azul petróleo con el escudo, el nombre y el menú; en escritorio, el menú se despliega en línea.
- **Tarjetas:** fondo blanco cálido, borde decorativo y esquinas de 10 px.
- **Botón principal:** latón con texto azul tinta; **secundario:** borde azul petróleo sin relleno.
- **Partidos:** fecha y hora a la izquierda, equipos en el centro y marcador o estado a la derecha.
- **Estados:** aplazado en ámbar, publicado en verde y borrador en gris, siempre con texto además del color.
- **Racha:** cuadros con G (verde pino sobre verde claro) y P (rojo teja sobre rosa claro), del más reciente al más antiguo; la letra va siempre, no solo el color.
- **Elegir entre dos (Vino / Faltó):** botones segmentados de 44 px; el seleccionado, relleno.
- **Cerrar sesión (panel):** abajo del menú lateral, siempre visible: con quién se ha iniciado sesión y un botón con borde e icono, no un enlace pequeño.
- **Campos:** borde de campo de la paleta y el error en rojo teja debajo del campo.

## Decisiones

Confirmadas el 2026-11-23.

- **Fuentes servidas desde la propia web** en lugar de Google Fonts.
- **Escala tipográfica** de la tabla anterior.
- **Bocetos en HTML** en lugar de Figma o Excalidraw: se hacen con la paleta y las fuentes reales y sirven de referencia directa para los componentes.
