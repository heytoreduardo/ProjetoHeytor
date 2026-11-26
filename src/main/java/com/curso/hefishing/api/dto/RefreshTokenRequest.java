package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Refresh token recebido no login ou na última renovação")
public record RefreshTokenRequest(

        @Schema(description = "Valor opaco do refresh token")
        @NotBlank(message = "Refresh token é obrigatório")
        String refreshToken
) {
}
