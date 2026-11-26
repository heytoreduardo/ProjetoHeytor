package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.StatusContaAcesso;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Novo status da conta de acesso")
public record StatusContaAcessoRequest(

        @Schema(description = "Status desejado", example = "BLOQUEADA")
        @NotNull(message = "Status é obrigatório")
        StatusContaAcesso status
) {
}
