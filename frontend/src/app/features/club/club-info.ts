/**
 * Datos de contacto y redes del club. El club es ficticio (`docs/01-vision/club.md`): todo está en
 * este fichero para cambiarlo en un solo sitio. Lo usan el pie y las páginas del club (H07).
 */
export const CLUB_INFO = {
  name: 'Los Chicharros V.C.',
  /** Dominio reservado para ejemplos (RFC 2606): no llega a ningún buzón real. */
  email: 'info@loschicharros.example',
  social: [
    { label: 'Instagram', url: 'https://www.instagram.com/loschicharrosvc' },
    { label: 'Facebook', url: 'https://www.facebook.com/loschicharrosvc' },
  ],
} as const;

/** Categorías de la temporada 2026-27 con sus años de nacimiento (ficha del club). */
export const JOIN_CATEGORIES: readonly { name: string; years: string }[] = [
  { name: 'Alevín', years: '2015 y 2016' },
  { name: 'Infantil', years: '2013 y 2014' },
  { name: 'Cadete', years: '2011 y 2012' },
  { name: 'Juvenil', years: '2009 y 2010' },
  { name: 'Sénior', years: '2008 y anteriores' },
];
