package com.loschicharros.api.matches.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Resultado de un partido (contrato OpenAPI, {@code MatchResultRequest}): los puntos de cada set,
 * de los que sale el marcador. {@code homeSets} y {@code awaySets} son opcionales y, si llegan,
 * tienen que coincidir con los sets. En un partido entre dos rivales los sets son opcionales y
 * basta el marcador (H42).
 */
public record MatchResultRequest(
    @Valid @Size(max = 5) List<SetScore> sets,
    @Min(0) @Max(3) Integer homeSets,
    @Min(0) @Max(3) Integer awaySets) {}
