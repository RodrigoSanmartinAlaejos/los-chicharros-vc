package com.loschicharros.api.users;

import java.time.Instant;

/**
 * Se ha emitido una invitación (H22). {@link InvitationMail} la envía cuando la transacción se
 * confirma, para que no salga un email de una cuenta que al final no se creó.
 *
 * @param email destinatario
 * @param firstName nombre de la persona, para el saludo
 * @param token token en claro del enlace
 * @param expiresAt cuándo caduca
 */
record InvitationIssued(String email, String firstName, String token, Instant expiresAt) {}
