package com.loschicharros.api.matches.dto;

import com.loschicharros.api.matches.MatchStatus;
import java.time.Instant;

/**
 * Cambio de un partido (contrato OpenAPI, {@code MatchPatchRequest}): aplazarlo, cancelarlo o
 * volver a programarlo (estado y hora). Lo que no llega no cambia. El resultado se registra en
 * {@code PUT /matches/{id}/result} (H38).
 */
public record MatchPatchRequest(MatchStatus status, Instant startsAt) {}
