package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.PerfilAcesso;
import com.curso.hefishing.domain.StatusContaAcesso;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;

@Schema(description = "Conta de acesso cadastrada")
public record ContaAcessoResponse(
        @Schema(description = "Identificador da conta", example = "1")
        Long id,
        @Schema(description = "Identificador da pessoa dona da conta", example = "1")
        Long pessoaId,
        @Schema(description = "Nome da pessoa dona da conta", example = "Heytor Eduardo")
        String nomePessoa,
        @Schema(description = "Login em minúsculas", example = "heytor.eduardo")
        String login,
        @Schema(description = "Situação da conta")
        StatusContaAcesso status,
        @Schema(description = "Perfis de acesso da conta")
        Set<PerfilAcesso> perfis
) {
}
