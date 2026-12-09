import {
  clubDay,
  clubDayMonth,
  clubToday,
  formatClubDate,
  formatClubDateLong,
  formatClubDateText,
  formatClubWeekdayShort,
  formatClubDateTime,
  formatClubTime,
  formatClubWeekday,
  fromClubInput,
  toClubInput,
} from './club-time';

describe('club-time', () => {
  it('pasa de UTC a la hora de Canarias en invierno y en verano', () => {
    expect(toClubInput('2026-12-05T10:00:00Z')).toBe('2026-12-05T10:00');
    expect(toClubInput('2026-10-03T09:30:00Z')).toBe('2026-10-03T10:30');
    // A las 23:30 UTC del 24 de octubre ya es día 25 en Canarias
    expect(toClubInput('2026-10-24T23:30:00Z')).toBe('2026-10-25T00:30');
  });

  it('pasa de la hora de Canarias a UTC', () => {
    expect(fromClubInput('2026-12-05T10:00')).toBe('2026-12-05T10:00:00.000Z');
    expect(fromClubInput('2026-10-03T10:30')).toBe('2026-10-03T09:30:00.000Z');
    expect(fromClubInput('2027-03-28T12:00')).toBe('2027-03-28T11:00:00.000Z');
  });

  it('escribe la fecha con el día de la semana y la hora del club', () => {
    expect(formatClubDateTime('2026-10-03T09:30:00Z')).toContain('03/10/2026');
    expect(formatClubDateTime('2026-10-03T09:30:00Z')).toContain('10:30');
  });

  it('escribe solo el día del club', () => {
    expect(formatClubDate('2026-11-14T10:00:00Z')).toBe('14/11/2026');
    // A las 23:30 UTC del 24 de octubre ya es día 25 en Canarias
    expect(formatClubDate('2026-10-24T23:30:00Z')).toBe('25/10/2026');
  });

  it('escribe solo la hora del club', () => {
    // En invierno Canarias va con UTC; en verano, una hora más
    expect(formatClubTime('2026-11-29T21:10:00Z')).toBe('21:10');
    expect(formatClubTime('2026-07-01T09:05:00Z')).toBe('10:05');
  });

  it('separa el día y el mes del club', () => {
    expect(clubDayMonth('2026-11-21T17:30:00Z')).toEqual({ day: '21', month: 'nov' });
    expect(clubDayMonth('2026-10-24T23:30:00Z')).toEqual({ day: '25', month: 'oct' });
  });

  it('nombra el día del club para el calendario', () => {
    expect(formatClubWeekday('2026-11-21T10:00:00Z')).toBe('Sábado 21 de noviembre');
    // 23:30 UTC del 24 de octubre ya es domingo 25 en Canarias (horario de verano)
    expect(formatClubWeekday('2026-10-24T23:30:00Z')).toBe('Domingo 25 de octubre');
    expect(clubDay('2026-10-24T23:30:00Z')).toBe('2026-10-25');
  });

  it('sabe qué día es hoy en el club', () => {
    expect(clubToday(new Date('2026-11-29T21:00:00Z'))).toBe('2026-11-29');
    // En verano, a las 23:30 UTC en Canarias ya es el día siguiente
    expect(clubToday(new Date('2026-07-01T23:30:00Z'))).toBe('2026-07-02');
  });

  it('escribe el día del club entero', () => {
    expect(formatClubDateLong('2026-11-14T10:00:00Z')).toBe('14 de noviembre de 2026');
    expect(formatClubDateLong('2026-10-24T23:30:00Z')).toBe('25 de octubre de 2026');
  });

  it('escribe el día del club como en la web pública', () => {
    expect(formatClubDateText('2026-11-14T10:00:00Z')).toBe('14 nov 2026');
    expect(formatClubDateText('2026-10-24T23:30:00Z')).toBe('25 oct 2026');
  });

  it('escribe el día de la semana corto del club', () => {
    expect(formatClubWeekdayShort('2026-12-12T10:30:00Z')).toBe('sáb 12 dic');
    // las 23:30 del sábado en UTC ya son el domingo en Canarias (horario de verano)
    expect(formatClubWeekdayShort('2026-10-24T23:30:00Z')).toBe('dom 25 oct');
  });
});
