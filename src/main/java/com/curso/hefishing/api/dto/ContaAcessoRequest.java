package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para criar a conta de acesso de uma pessoa")
public record ContaAcessoRequest(

        @Schema(description = "Identificador de uma pessoa ativa", example = "1")
        @NotNull(message = "Pessoa é obrigatória")
        @Positive(message = "Identificador da pessoa deve ser positivo")
        Long pessoaId,

        @Schema(description = "Login único, guardado em minúsculas", example = "heytor.eduardo")
        @NotBlank(message = "Login é obrigatório")
        @Size(min = 3, max = 80, message = "Login deve possuir entre 3 e 80 caracteres")
        @Pattern(
                regexp = "^[A-Za-z0-9._-]+$",
                message = "Login deve usar apenas letras, números, ponto, hífen e sublinhado")
        String login,

        @Schema(description = "Senha com 12 a 72 caracteres, nunca devolvida pela API", example = "isca-viva-no-rio-2026")
        @NotBlank(message = "Senha é obrigatória")
        @Size(min = 12, max = 72, message = "Senha deve possuir entre 12 e 72 caracteres")
        String senha
) {
}
