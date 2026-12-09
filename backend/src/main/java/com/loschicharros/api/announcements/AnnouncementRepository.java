package com.loschicharros.api.announcements;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

  /**
   * Avisos del más reciente al más antiguo, con filtros opcionales ({@code null}: sin filtro).
   *
   * @param authorId solo los de esa cuenta
   */
  @Query(
      value =
          "SELECT a FROM Announcement a LEFT JOIN FETCH a.team LEFT JOIN FETCH a.recipient"
              + " WHERE (:audience IS NULL OR a.audience = :audience)"
              + " AND (:teamId IS NULL OR a.team.id = :teamId)"
              + " AND (:authorId IS NULL OR a.author.id = :authorId)"
              + " ORDER BY a.publishedAt DESC, a.id DESC",
      countQuery =
          "SELECT COUNT(a) FROM Announcement a"
              + " WHERE (:audience IS NULL OR a.audience = :audience)"
              + " AND (:teamId IS NULL OR a.team.id = :teamId)"
              + " AND (:authorId IS NULL OR a.author.id = :authorId)")
  Page<Announcement> search(
      @Param("audience") Audience audience,
      @Param("teamId") Long teamId,
      @Param("authorId") Long authorId,
      Pageable pageable);

  @Modifying
  @Query("DELETE FROM Announcement a WHERE a.team.id = :teamId")
  void deleteByTeamId(@Param("teamId") Long teamId);
}
