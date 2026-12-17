# Glosario

Última revisión: 2026-12-17.

Términos del dominio del club y su nombre en el código. Cada palabra tiene un solo significado en todo el proyecto: si aparece un término nuevo, se añade aquí en el mismo PR. Las tablas, rutas y reglas de nombres están en las [reglas técnicas](../07-desarrollo/reglas-tecnicas.md).

## Club y temporada

| Término | Significado | En el código |
| --- | --- | --- |
| Temporada | Periodo de competición, de septiembre a junio (2026-27). Solo una está activa | `Season` |
| Categoría | Grupo de edad: alevín, infantil, cadete, juvenil o sénior, masculina o femenina. Solo se usa con este sentido | `Category` |
| Equipo | Equipo de una categoría en una temporada; puede ser del club o rival | `Team` (`ownClub`) |
| Instalación | Pabellón donde se juega o se entrena | `Venue` |
| Geocodificar | Obtener las coordenadas de una instalación a partir de su dirección, para situarla en el mapa | `latitude`, `longitude` |

## Personas y cuentas

| Término | Significado | En el código |
| --- | --- | --- |
| Persona | Jugador, entrenador o tutor, tenga o no cuenta | `Person` |
| Usuario | Cuenta de acceso a la web; opcional para una persona ([ADR-003](../adr/003-person-user-split.md)) | `User` |
| Rol | Lo que una cuenta puede hacer: socio, tutor, entrenador, coordinador, comunicación, tesorero o administrador | `Role` |
| Socio | Persona con cuenta que juega en el club o es miembro | Rol `MEMBER` |
| Tutor | Adulto con cuenta que gestiona a uno o varios menores | Rol `GUARDIAN` |
| Tutela | Relación entre un tutor y un menor | `Guardianship` |
| Invitación | Email que el administrador envía a una persona para que cree la contraseña de su cuenta; caduca y solo sirve una vez | `AccountToken` de tipo `INVITATION` |
| Recuperación de contraseña | Email con un enlace de un solo uso para poner una contraseña nueva | `AccountToken` de tipo `PASSWORD_RESET` |
| Área privada | Páginas de cada usuario con sesión: su perfil, sus equipos, sus partidos y sus avisos; el tutor y el entrenador tienen además las suyas | Rutas bajo `/me` en la API |
| Menor | Persona de menos de 18 años; no tiene cuenta propia | `Person` sin `User` |
| Pertenencia | Relación de una persona con un equipo, como jugador o entrenador | `TeamMembership` |
| Plantilla | Conjunto de pertenencias de un equipo | `/teams/{id}/roster` |
| Dorsal | Número de camiseta de un jugador en un equipo | `shirtNumber` |
| Consentimiento de imagen | Permiso para mostrar la foto de una persona; si es menor, lo da su tutor | `imageConsent` |
| Registro de actividad | Anotación de quién hizo algo en la web, qué, cuándo y desde dónde (IP recortada), sin valores; solo lo consulta el administrador. No es el historial de cambios | `ActivityLog` |

## Competición

| Término | Significado | En el código |
| --- | --- | --- |
| Competición | Liga de una categoría en una temporada | `Competition` |
| Jornada | Ronda de una competición en la que cada equipo juega como mucho un partido | `Matchday` |
| Partido | Encuentro entre un equipo local y uno visitante | `Match` |
| Set | Parte de un partido que gana el primero en llegar a 25 puntos (15 en el quinto) con 2 de ventaja | `MatchSet` |
| Marcador de sets | Resultado del partido en sets (3-1); gana quien llega a 3 | `homeSets`, `awaySets` |
| Partido del club / entre rivales | Partido en el que juega un equipo del club (se introducen los puntos de cada set) / entre dos equipos rivales (basta el marcador de sets) | `ownClub` de los equipos |
| Incomparecencia | El equipo no se presenta: pierde 3-0 (25-0 por set) y se le restan puntos de sanción | Estado `FORFEITED` |
| Aplazado / cancelado | Partido que no se juega en su fecha / que no se juega; no suman puntos | `POSTPONED`, `CANCELLED` |
| Clasificación | Tabla de una competición: puntos, partidos, sets y puntos de sanción | `Standing` |
| Puntos de sanción | Puntos que se restan a un equipo por incomparecencia | `penaltyPoints` |
| Cociente de sets | Sets ganados entre sets perdidos; tercer criterio de desempate | Calculado |
| Cociente de puntos | Puntos ganados entre puntos perdidos, solo con los partidos que tienen puntos por set; cuarto criterio de desempate | Calculado |
| Enfrentamientos directos | Partidos entre los equipos empatados; sus cocientes de sets y de puntos son el último criterio de desempate. Si aún empatan, comparten posición hasta que la federación lo resuelva | Calculado |
| Racha | Resultados de los últimos partidos de un equipo (ganado o perdido); es pública | Calculada |
| Historial de cambios | Registro de quién cambió un resultado, cuándo, y el valor anterior y el nuevo; solo lo consulta el administrador | `AuditLog` |

## Día a día del equipo

| Término | Significado | En el código |
| --- | --- | --- |
| Convocatoria | Llamada de un entrenador a un jugador para un partido, con su respuesta. El jugador puede ser de su plantilla o de otro equipo del club | `CallUp` |
| Respuesta | «Asisto», «No asisto» o pendiente; la da el jugador o, si es menor, su tutor | `ATTENDING`, `NOT_ATTENDING`, `PENDING` |
| Fecha límite | Hasta cuándo se puede responder o cambiar la respuesta a una convocatoria; la pone el entrenador | `respondBy` |
| Horario de entrenamientos | Días, hora, duración e instalación en que entrena un equipo cada semana; genera las sesiones de la temporada | `TrainingSchedule` |
| Entrenamiento | Sesión de entrenamiento de un equipo en una instalación, generada por el horario o suelta; se puede mover o cancelar | `TrainingSession` |
| Pase de lista | Marcar quién fue a un entrenamiento | `PUT /trainings/{id}/attendance` |
| Asistencia | Si un jugador fue a un entrenamiento y, si no, el motivo | `Attendance` |
| Porcentaje de asistencia | Entrenamientos a los que fue un jugador entre los entrenamientos no cancelados de su equipo en los que ya se pasó lista | Calculado |

## Comunicación y cuotas

| Término | Significado | En el código |
| --- | --- | --- |
| Noticia | Publicación de la parte pública: crónica, evento o comunicado | `NewsArticle` |
| Crónica / evento / comunicado | Tipos de noticia | `MATCH_REPORT`, `EVENT`, `STATEMENT` |
| Aviso | Mensaje privado al club, a un equipo o a una persona. Solo se usa con este sentido | `Announcement` |
| Destinatario de un aviso | El club entero, un equipo (sus jugadores, los tutores de sus menores y sus entrenadores) o una persona (o sus tutores, si es menor) | `audience`: `CLUB`, `TEAM`, `PERSON` |
| Cuota | Importe que debe pagar una persona en una temporada; si es menor, la ve y la paga su tutor | `MembershipFee` |
| Estado de la cuota | Pendiente, pagada, vencida (pasó la fecha sin pagar y aún se puede pagar) o anulada (baja o error, sin borrarla) | `PENDING`, `PAID`, `OVERDUE`, `CANCELLED` |
| Pago | Abono de una cuota, online o manual | `Payment` |
| Pago manual / online | Pago en efectivo o por transferencia que registra el tesorero / pago con tarjeta desde la web, confirmado por Stripe | `method` del pago |
| Recordatorio de cuota | Email a quien tiene una cuota pendiente o vencida | `Notification` |
| Calendario iCal | Enlace al que se suscribe el calendario del móvil para ver los partidos de un equipo | `/teams/{id}/calendar.ics` |

## Entornos

| Término | Significado | En el código |
| --- | --- | --- |
| Producción | La web que usan los visitantes y el club; se despliega solo con una versión aprobada | `prod` |
| Entorno de pruebas | Copia de la web, con su propia base de datos, donde se prueba `develop` antes de cada versión; no aparece en los buscadores | `staging` |
