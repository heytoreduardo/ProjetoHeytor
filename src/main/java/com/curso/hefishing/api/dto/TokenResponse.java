package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Tokens emitidos no login e na renovação da sessão")
public record TokenResponse(
        @Schema(description = "JWT assinado, enviado no cabeçalho Authorization")
        String accessToken,
        @Schema(description = "Esquema do cabeçalho Authorization", example = "Bearer")
        String tokenType,
        @Schema(description = "Validade do token em segundos", example = "1800")
        long expiresIn,
        @Schema(description = "Instante em que o token expira", example = "2026-11-26T21:30:00Z")
        Instant expiresAt,
        @Schema(description = "Refresh token opaco, de uso único, enviado só aos endpoints de sessão")
        String refreshToken,
        @Schema(description = "Instante em que a sessão deixa de poder ser renovada", example = "2026-11-27T05:00:00Z")
        Instant refreshTokenExpiresAt
) {
}
