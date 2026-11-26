package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Fornecedor cadastrado")
public record FornecedorResponse(
        @Schema(description = "Identificador do fornecedor", example = "1")
        Long id,
        @Schema(
                description = "Razão social do fornecedor",
                example = "Pesca Forte Equipamentos Ltda"
        )
        String razaoSocial,
        @Schema(description = "CNPJ com 14 dígitos, sem pontuação", example = "98765432000110")
        String cnpj,
        @Schema(description = "Situação do fornecedor")
        Status status
) {
}
