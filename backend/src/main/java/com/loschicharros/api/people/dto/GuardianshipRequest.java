package com.loschicharros.api.people.dto;

import com.loschicharros.api.people.Relationship;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Tutor que se añade a un menor (contrato OpenAPI, {@code GuardianshipRequest}; H31). */
public record GuardianshipRequest(
    @NotNull @Positive Long guardianId, @NotNull Relationship relationship) {}
