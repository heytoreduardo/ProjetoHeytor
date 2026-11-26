package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para trocar a senha da conta autenticada")
public record AlterarSenhaRequest(

        @Schema(description = "Senha atual da conta", example = "isca-viva-no-rio-2026")
        @NotBlank(message = "Senha atual é obrigatória")
        @Size(max = 72, message = "Senha atual deve possuir no máximo 72 caracteres")
        String senhaAtual,

        @Schema(description = "Nova senha com 12 a 72 caracteres", example = "molinete-leve-na-pedra-2026")
        @NotBlank(message = "Nova senha é obrigatória")
        @Size(min = 12, max = 72, message = "Nova senha deve possuir entre 12 e 72 caracteres")
        String novaSenha
) {
}
