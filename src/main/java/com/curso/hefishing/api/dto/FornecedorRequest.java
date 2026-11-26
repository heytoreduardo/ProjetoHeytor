package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar um fornecedor")
public record FornecedorRequest(

        @Schema(

                description = "Razão social do fornecedor",

                example = "Pesca Forte Equipamentos Ltda"

        )
        @NotBlank(message = "Razão social é obrigatória")
        @Size(max = 150, message = "Razão social deve possuir no máximo 150 caracteres")
        String razaoSocial,

        @Schema(description = "CNPJ com 14 dígitos, sem pontuação", example = "98765432000110")
        @NotBlank(message = "CNPJ é obrigatório")
        @Pattern(
                regexp = "\\d{14}",
                message = "CNPJ deve possuir exatamente 14 dígitos"
        )
        String cnpj
) {
}
