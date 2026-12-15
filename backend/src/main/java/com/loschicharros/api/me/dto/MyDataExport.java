package com.loschicharros.api.me.dto;

import com.loschicharros.api.announcements.dto.AnnouncementResponse;
import com.loschicharros.api.callups.dto.MyCallUp;
import com.loschicharros.api.trainings.dto.ExportedAttendance;
import java.time.Instant;
import java.util.List;

/**
 * Todo lo que el club guarda de mí y de mis menores (contrato OpenAPI, {@code MyDataExport}; H36,
 * RNF-20): sin contraseña, tokens ni datos de otras personas.
 *
 * @param exportedAt cuándo se generó
 * @param account mi cuenta, mis roles y mi persona
 * @param memberships mis pertenencias y las de mis menores, de todas las temporadas
 * @param dependants mis menores, con sus datos y sus equipos de la temporada activa
 * @param announcements los avisos que me llegan
 * @param callUps mis convocatorias y las de mis menores, también las pasadas (T22)
 * @param attendance mi asistencia y la de mis menores, entrenamiento a entrenamiento (T22)
 */
public record MyDataExport(
    Instant exportedAt,
    MeResponse account,
    List<ExportedMembership> memberships,
    List<Dependant> dependants,
    List<AnnouncementResponse> announcements,
    List<MyCallUp> callUps,
    List<ExportedAttendance> attendance) {}
