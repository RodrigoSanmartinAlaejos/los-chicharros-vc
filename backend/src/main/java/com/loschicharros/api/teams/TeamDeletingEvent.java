package com.loschicharros.api.teams;

/**
 * Se va a borrar un equipo (dentro de la misma transacción): quien guarde filas que apuntan a él
 * sin {@code ON DELETE} las borra antes, como los avisos al equipo (H34).
 *
 * @param teamId equipo que se borra
 */
public record TeamDeletingEvent(Long teamId) {}
