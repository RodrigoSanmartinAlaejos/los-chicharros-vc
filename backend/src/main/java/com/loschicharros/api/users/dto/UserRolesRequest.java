package com.loschicharros.api.users.dto;

import com.loschicharros.api.users.Role;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

/**
 * Roles nuevos de una cuenta (contrato OpenAPI, {@code UserRolesRequest}). Sin {@code GUARDIAN},
 * que lo dan las tutelas (H26).
 *
 * @param roles todos los roles que tendrá, menos el de tutor
 */
public record UserRolesRequest(@NotNull Set<@NotNull Role> roles) {}
