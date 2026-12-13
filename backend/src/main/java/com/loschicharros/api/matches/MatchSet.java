package com.loschicharros.api.matches;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Puntos de un set de un partido (tabla {@code match_sets}, H38). Se guarda y se sustituye siempre
 * junto con su partido; las reglas del set las comprueba {@link SetRules} y la base de datos.
 */
@Embeddable
public class MatchSet {

  @JdbcTypeCode(SqlTypes.TINYINT)
  @Column(nullable = false)
  private int number;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(name = "home_points", nullable = false)
  private int homePoints;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(name = "away_points", nullable = false)
  private int awayPoints;

  protected MatchSet() {}

  public MatchSet(int number, int homePoints, int awayPoints) {
    this.number = number;
    this.homePoints = homePoints;
    this.awayPoints = awayPoints;
  }

  public int getNumber() {
    return number;
  }

  public int getHomePoints() {
    return homePoints;
  }

  public int getAwayPoints() {
    return awayPoints;
  }
}
