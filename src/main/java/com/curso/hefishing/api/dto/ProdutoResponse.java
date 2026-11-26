package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Produto cadastrado")
public record ProdutoResponse(
        @Schema(description = "Identificador do produto", example = "1")
        Long id,
        @Schema(description = "Código de barras único do produto", example = "7890000000999")
        String codigoBarras,
        @Schema(description = "Descrição comercial", example = "Molinete 3000 Premium")
        String descricao,
        @Schema(description = "Saldo atual em estoque", example = "25.000")
        BigDecimal saldoEstoque,
        @Schema(description = "Preço atual por unidade", example = "259.90")
        BigDecimal valorUnitario,
        @Schema(description = "Limite usado para indicar reposição", example = "5.000")
        BigDecimal estoqueMinimo,
        @Schema(description = "Saldo multiplicado pelo valor unitário", example = "6497.50")
        BigDecimal valorEstoque,
        @Schema(description = "Data em que o produto foi cadastrado", example = "2026-11-26")
        LocalDate dataCadastro,
        @Schema(description = "Situação do produto")
        Status status,
        @Schema(description = "Identificador do grupo", example = "1")
        Long grupoId,
        @Schema(description = "Nome do grupo", example = "Molinetes")
        String grupoNome,
        @Schema(
                description = "Identificador do fornecedor, quando houver",
                example = "1",
                nullable = true
        )
        Long fornecedorId,
        @Schema(
                description = "Razão social do fornecedor, quando houver",
                example = "Pesca Forte Equipamentos Ltda",
                nullable = true
        )
        String fornecedorRazaoSocial
) {
}
