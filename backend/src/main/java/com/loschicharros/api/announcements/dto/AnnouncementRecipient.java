package com.loschicharros.api.announcements.dto;

/**
 * Persona a la que se puede mandar un aviso (contrato OpenAPI, {@code AnnouncementRecipient}): solo
 * el id y el nombre completo, sin teléfono ni fecha de nacimiento.
 */
public record AnnouncementRecipient(Long id, String fullName) {}
