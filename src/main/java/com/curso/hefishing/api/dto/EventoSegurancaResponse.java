package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.TipoEventoSeguranca;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Evento de segurança registrado pela aplicação")
public record EventoSegurancaResponse(
        @Schema(description = "Identificador do evento", example = "42")
        Long id,
        @Schema(description = "Tipo do evento", example = "LOGIN_FALHA")
        TipoEventoSeguranca tipo,
        @Schema(description = "Instante em que o evento ocorreu", example = "2026-11-26T21:00:00Z")
        Instant ocorridoEm,
        @Schema(description = "Conta que iniciou a ação, quando conhecida", example = "1")
        Long atorContaId,
        @Schema(description = "Conta afetada pela ação, quando conhecida", example = "2")
        Long alvoContaId,
        @Schema(description = "Endereço da conexão observado no login", example = "127.0.0.1")
        String enderecoOrigem
) {
}
