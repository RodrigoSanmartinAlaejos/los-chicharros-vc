package com.loschicharros.api.callups.dto;

import com.loschicharros.api.callups.CallUpResponseValue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Responder a una convocatoria (contrato OpenAPI, {@code CallUpAnswerRequest}; H45).
 *
 * @param response {@code ATTENDING} o {@code NOT_ATTENDING}
 * @param comment opcional, hasta 200 caracteres
 */
public record CallUpAnswerRequest(
    @NotNull CallUpResponseValue response, @Size(max = 200) String comment) {}
