package com.loschicharros.api.news.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo en Markdown para la vista previa del editor (contrato OpenAPI, {@code
 * NewsPreviewRequest}).
 */
public record NewsPreviewRequest(@NotNull @Size(max = 50_000) String content) {}
