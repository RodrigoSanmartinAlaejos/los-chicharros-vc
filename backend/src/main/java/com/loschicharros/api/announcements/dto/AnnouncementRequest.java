package com.loschicharros.api.announcements.dto;

import com.loschicharros.api.announcements.Audience;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Aviso que se publica (contrato OpenAPI, {@code AnnouncementRequest}): {@code teamId} solo y
 * obligatorio con {@code TEAM}, {@code recipientId} solo y obligatorio con {@code PERSON}.
 */
public record AnnouncementRequest(
    @NotNull Audience audience,
    Long teamId,
    Long recipientId,
    @NotBlank @Size(max = 150) String title,
    @NotBlank @Size(max = 5000) String body) {}
