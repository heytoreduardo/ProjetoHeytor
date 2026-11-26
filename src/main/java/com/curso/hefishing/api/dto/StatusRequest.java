package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Novo status do registro")
public record StatusRequest(

        @Schema(description = "Status desejado")
        @NotNull(message = "Status é obrigatório")
        Status status
) {
}
