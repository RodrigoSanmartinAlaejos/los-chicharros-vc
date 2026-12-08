package com.loschicharros.api.auth;

import java.time.Instant;

/**
 * Se ha emitido un enlace para recuperar la contraseña (H24). {@link PasswordResetMail} lo envía
 * cuando la transacción se confirma.
 *
 * @param email destinatario
 * @param firstName nombre de la persona, para el saludo; vacío si la cuenta no tiene persona
 * @param token token en claro del enlace
 * @param expiresAt cuándo caduca
 */
record PasswordResetIssued(String email, String firstName, String token, Instant expiresAt) {}
