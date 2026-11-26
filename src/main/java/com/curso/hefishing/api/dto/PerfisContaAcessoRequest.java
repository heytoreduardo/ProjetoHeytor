package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.PerfilAcesso;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

@Schema(description = "Perfis que substituem os perfis atuais da conta")
public record PerfisContaAcessoRequest(

        @Schema(description = "Perfis de acesso da conta", example = "[\"OPERADOR\", \"ADMINISTRADOR\"]")
        @NotEmpty(message = "Informe ao menos um perfil")
        Set<PerfilAcesso> perfis
) {
}
