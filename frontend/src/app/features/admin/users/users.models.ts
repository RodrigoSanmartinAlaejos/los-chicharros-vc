// Tipos del contrato OpenAPI (etiqueta «Usuarios»). Las fechas con hora viajan en ISO 8601 (UTC).
import { Role } from '../../../core/auth/roles';
import { Person } from '../people/people.models';

/** Cuenta tal como la ve el administrador (H22, H26). */
export interface User {
  id: number;
  email: string;
  /** `null` solo en el administrador inicial. */
  person: Person | null;
  roles: Role[];
  active: boolean;
  /** `true` mientras no ha creado su contraseña. */
  invitationPending: boolean;
  /** Cuándo caduca la invitación que sigue sirviendo; `null` si no hay ninguna. */
  invitationExpiresAt: string | null;
  deletionRequested: boolean;
}

/** Cuenta nueva: persona adulta, email y roles (sin `GUARDIAN`, que lo dan las tutelas). */
export interface UserCreateRequest {
  personId: number;
  email: string;
  roles: Role[];
}

/** Cambios en una cuenta (H26): lo que no llega, no cambia. */
export interface UserPatchRequest {
  active?: boolean;
  email?: string;
}

/** Una petición de borrado de datos (`DeletionRequestResponse`, H37). */
export interface DeletionRequest {
  id: number;
  user: {
    id: number;
    email: string;
    /** «Persona eliminada» si ya se atendió; `null` si la cuenta no tiene persona. */
    fullName: string | null;
  };
  requestedAt: string;
  /** 30 días después de `requestedAt` (RNF-20). */
  dueAt: string;
  /** `null` mientras está pendiente. */
  completedAt: string | null;
}
