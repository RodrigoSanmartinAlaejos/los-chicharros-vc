package com.loschicharros.api.me.dto;

import com.loschicharros.api.matches.dto.MatchResponse;
import com.loschicharros.api.people.dto.PublicPerson;
import java.util.List;

/**
 * Un próximo partido de mis equipos o de los de mis menores (contrato OpenAPI, {@code MyMatch};
 * H30), con quién juega o entrena en él: yo, mis menores o varios a la vez.
 */
public record MyMatch(MatchResponse match, List<PublicPerson> people) {}
