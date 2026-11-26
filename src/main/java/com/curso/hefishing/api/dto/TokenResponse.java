package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Token de acesso emitido no login")
public record TokenResponse(
        @Schema(description = "JWT assinado, enviado no cabeçalho Authorization")
        String accessToken,
        @Schema(description = "Esquema do cabeçalho Authorization", example = "Bearer")
        String tokenType,
        @Schema(description = "Validade do token em segundos", example = "1800")
        long expiresIn,
        @Schema(description = "Instante em que o token expira", example = "2026-11-26T21:30:00Z")
        Instant expiresAt
) {
}
