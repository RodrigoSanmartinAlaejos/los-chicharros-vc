// Hora del club (Canarias). La API guarda las fechas con hora en UTC; la web y el panel las muestran
// (y el panel las pide) en la hora de Canarias, esté donde esté quien lo usa.

export const CLUB_ZONE = 'Atlantic/Canary';

const DATE_TIME = new Intl.DateTimeFormat('es-ES', {
  weekday: 'short',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  timeZone: CLUB_ZONE,
});

const DATE = new Intl.DateTimeFormat('es-ES', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  timeZone: CLUB_ZONE,
});

const DATE_TEXT = new Intl.DateTimeFormat('es-ES', {
  day: 'numeric',
  month: 'short',
  year: 'numeric',
  timeZone: CLUB_ZONE,
});

const DATE_LONG = new Intl.DateTimeFormat('es-ES', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
  timeZone: CLUB_ZONE,
});

const WEEKDAY = new Intl.DateTimeFormat('es-ES', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
  timeZone: CLUB_ZONE,
});

const WEEKDAY_SHORT = new Intl.DateTimeFormat('es-ES', {
  weekday: 'short',
  day: 'numeric',
  month: 'short',
  timeZone: CLUB_ZONE,
});

const TIME = new Intl.DateTimeFormat('es-ES', {
  hour: '2-digit',
  minute: '2-digit',
  timeZone: CLUB_ZONE,
});

const PARTS = new Intl.DateTimeFormat('en-GB', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
  timeZone: CLUB_ZONE,
});

/** «sáb, 03/10/2026, 09:30» en la hora del club. */
export function formatClubDateTime(iso: string): string {
  return DATE_TIME.format(new Date(iso));
}

/** «14/11/2026»: el día del club en que cae ese instante. */
export function formatClubDate(iso: string): string {
  return DATE.format(new Date(iso));
}

/** «14 nov 2026»: el día del club, como se escribe en la web pública. */
export function formatClubDateText(iso: string): string {
  return DATE_TEXT.format(new Date(iso)).replace('.', '');
}

/** «14 de noviembre de 2026»: el día del club, escrito entero (detalle de noticia). */
export function formatClubDateLong(iso: string): string {
  return DATE_LONG.format(new Date(iso));
}

/** «Sábado 21 de noviembre»: el día del club como cabecera del calendario. */
export function formatClubWeekday(iso: string): string {
  const parts = WEEKDAY.formatToParts(new Date(iso));
  const part = (type: string) => parts.find((p) => p.type === type)?.value ?? '';
  const weekday = part('weekday');
  return `${weekday.charAt(0).toUpperCase()}${weekday.slice(1)} ${part('day')} de ${part('month')}`;
}

/** «sáb 12 dic»: el día del club, corto (próximos partidos de «Mi área»). */
export function formatClubWeekdayShort(iso: string): string {
  const parts = WEEKDAY_SHORT.formatToParts(new Date(iso));
  const part = (type: string) => parts.find((p) => p.type === type)?.value.replace('.', '') ?? '';
  return `${part('weekday')} ${part('day')} ${part('month')}`;
}

/** «2026-11-21»: el día del club en que cae ese instante, para agrupar por días. */
export function clubDay(iso: string): string {
  return toClubInput(iso).slice(0, 10);
}

const DAY_MONTH = new Intl.DateTimeFormat('es-ES', {
  timeZone: CLUB_ZONE,
  day: 'numeric',
  month: 'short',
});

/** Día y mes en el club, sin año: «2 dic». */
export function formatClubDayMonth(iso: string): string {
  return DAY_MONTH.format(new Date(iso)).replace('.', '');
}

/** Día y mes del club por separado, para apilarlos: `{ day: '21', month: 'nov' }`. */
export function clubDayMonth(iso: string): { day: string; month: string } {
  const parts = DATE_TEXT.formatToParts(new Date(iso));
  const part = (type: string) => parts.find((p) => p.type === type)?.value ?? '';
  return { day: part('day'), month: part('month').replace('.', '') };
}

/** Hoy en el club, «2026-11-29»: para los filtros `from` y `to` de la API, que van por días. */
export function clubToday(now = new Date()): string {
  return toClubInput(now.toISOString()).slice(0, 10);
}

/** «21:10»: la hora del club en que cae ese instante. */
export function formatClubTime(iso: string): string {
  return TIME.format(new Date(iso));
}

/** Valor para un `<input type="datetime-local">`: «2026-10-03T09:30» en la hora del club. */
export function toClubInput(iso: string): string {
  const parts = Object.fromEntries(
    PARTS.formatToParts(new Date(iso)).map((part) => [part.type, part.value]),
  );
  return `${parts['year']}-${parts['month']}-${parts['day']}T${parts['hour']}:${parts['minute']}`;
}

/** Instante en UTC (ISO 8601) de una fecha y hora del club escrita como «2026-10-03T09:30». */
export function fromClubInput(local: string): string {
  const wall = Date.parse(`${local}:00Z`);
  // Se ajusta dos veces por si el primer intento cae al otro lado de un cambio de hora
  let utc = wall - offsetAt(wall);
  utc = wall - offsetAt(utc);
  return new Date(utc).toISOString();
}

/** Diferencia entre la hora del club y UTC en un instante, en milisegundos. */
function offsetAt(instant: number): number {
  return Date.parse(`${toClubInput(new Date(instant).toISOString())}:00Z`) - instant;
}
