import { Relationship } from '../../admin/people/people.models';
import { categoryName } from '../../configuration/configuration.models';
import { DependantTeam } from '../me.api';

/** Qué es el tutor del menor, dicho a él: «Eres su padre». */
export const YOU_ARE: Readonly<Record<Relationship, string>> = {
  MOTHER: 'Eres su madre',
  FATHER: 'Eres su padre',
  LEGAL_GUARDIAN: 'Eres su tutor legal',
};

/** «LM» para «Lucía Martín». */
export function initials(firstName: string, lastName: string): string {
  return `${firstName.charAt(0)}${lastName.charAt(0)}`.toUpperCase();
}

/** El equipo del club por su categoría («Infantil femenina»); otro, por su nombre. */
export function teamName(item: DependantTeam): string {
  return item.team.ownClub ? categoryName(item.team.category) : item.team.name;
}

/** «Infantil femenina · dorsal 1» (lista de mis menores). */
export function teamSummary(item: DependantTeam): string {
  return item.shirtNumber === null
    ? teamName(item)
    : `${teamName(item)} · dorsal ${item.shirtNumber}`;
}

/** «Colocadora · entrena Marta L.» (ficha del menor). */
export function teamDetails(item: DependantTeam): string {
  const parts: string[] = [];
  if (item.type === 'COACH') {
    parts.push('Entrenador');
  } else if (item.position) {
    parts.push(item.position.charAt(0).toUpperCase() + item.position.slice(1));
  }
  if (item.coaches.length > 0) {
    parts.push(`entrena ${item.coaches.map((c) => c.displayName).join(' y ')}`);
  }
  return parts.join(' · ');
}
