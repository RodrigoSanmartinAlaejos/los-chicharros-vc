package com.loschicharros.api.trainings.dto;

import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.dto.TeamSummary;
import java.util.List;

/**
 * Un próximo entrenamiento mío o de mis menores (contrato OpenAPI, {@code MyTraining}; H51).
 *
 * @param people quién entrena en esa sesión (yo o mis menores)
 */
public record MyTraining(
    TrainingSessionResponse session, TeamSummary team, List<PublicPerson> people) {}
