package com.loschicharros.api.standings;

import com.loschicharros.api.standings.dto.StandingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Clasificación de una competición (contrato OpenAPI, etiqueta «Competiciones»). Es pública y solo
 * se lee: desde H39 se calcula sola con los resultados y nadie la edita.
 */
@Tag(name = "Competiciones")
@RestController
@RequestMapping("/api/v1/competitions/{id}/standings")
class StandingController {

  private final StandingService standings;

  StandingController(StandingService standings) {
    this.standings = standings;
  }

  @Operation(
      summary = "Clasificación de una competición",
      description =
          "Calculada con los partidos finalizados (H39): puntos, partidos ganados, cociente de"
              + " sets, cociente de puntos y, si persiste, los dos cocientes solo entre los"
              + " empatados; si aún empatan, comparten puesto con tieUnresolved.")
  @GetMapping
  List<StandingResponse> findByCompetition(@PathVariable Long id) {
    return standings.findByCompetition(id);
  }
}
