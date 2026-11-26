package com.curso.hefishing.api.dto;

import com.curso.hefishing.api.validation.CpfValido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar ou alterar uma pessoa")
public record PessoaRequest(

        @Schema(description = "Nome completo", example = "Carlos Almeida")
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 150, message = "Nome deve possuir no máximo 150 caracteres")
        String nome,

        @Schema(description = "E-mail único, guardado em minúsculas", example = "carlos@example.com")
        @NotBlank(message = "E-mail é obrigatório")
        @Email(message = "E-mail inválido")
        @Size(max = 180, message = "E-mail deve possuir no máximo 180 caracteres")
        String email,

        @Schema(description = "CPF único com 11 dígitos, sem pontuação", example = "52998224725")
        @NotBlank(message = "CPF é obrigatório")
        @CpfValido
        String cpf
) {
}
