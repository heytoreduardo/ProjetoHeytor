package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.ItemVendaRequest;
import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.dto.VendaRequest;
import com.curso.hefishing.api.dto.VendaResponse;
import com.curso.hefishing.api.dto.VendaResumoResponse;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.VendaMapper;
import com.curso.hefishing.domain.StatusVenda;
import com.curso.hefishing.domain.Venda;
import com.curso.hefishing.service.VendaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;

@Tag(name = "Vendas", description = "Abertura, composição, finalização e cancelamento de vendas")
@RestController
@RequestMapping("/api/vendas")
public class VendaController {

    private final VendaService vendaService;
    private final VendaMapper vendaMapper;

    public VendaController(
            VendaService vendaService,
            VendaMapper vendaMapper) {
        this.vendaService = vendaService;
        this.vendaMapper = vendaMapper;
    }

    @Operation(
            summary = "Abrir venda",
            description = "Cria uma venda aberta para um cliente e um vendedor. O vendedor "
                    + "deve ter a função de vendedor ou gerente."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Venda aberta"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos, participante inativo ou função inadequada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Cliente ou colaborador não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping
    public ResponseEntity<VendaResponse> cadastrar(
            @Valid @RequestBody VendaRequest request) {

        Venda salva = vendaService.cadastrar(
                request.clienteId(),
                request.vendedorId()
        );

        VendaResponse response =
                vendaMapper.toResponse(salva);

        URI location = URI.create(
                "/api/vendas/" + salva.getId()
        );

        return ResponseEntity.created(location).body(response);
    }

    @Operation(
            summary = "Consultar venda por ID",
            description = "Retorna a venda completa, com itens e total calculado."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Venda encontrada"),
        @ApiResponse(
                responseCode = "404",
                description = "Venda não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<VendaResponse> buscarPorId(
            @Parameter(description = "Identificador da venda", example = "1")
            @PathVariable Long id) {

        Venda venda = vendaService.buscarPorId(id);

        return ResponseEntity.ok(
                vendaMapper.toResponse(venda)
        );
    }

    @Operation(
            summary = "Pesquisar vendas",
            description = "Filtros opcionais e combináveis, retornando o resumo de cada venda "
                    + "sem os itens. Paginação por page (iniciado em zero), size (padrão "
                    + "20, máximo 100) e sort. Ordena por id, dataVenda ou status."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de vendas"),
        @ApiResponse(
                responseCode = "400",
                description = "Período, paginação ou ordenação inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping
    public ResponseEntity<PaginaResponse<VendaResumoResponse>> pesquisar(
            @Parameter(description = "Situação da venda", example = "ABERTA")
            @RequestParam(required = false) StatusVenda status,
            @Parameter(description = "Identificador do cliente", example = "1")
            @RequestParam(required = false) Long clienteId,
            @Parameter(description = "Identificador do vendedor", example = "1")
            @RequestParam(required = false) Long vendedorId,
            @Parameter(description = "Primeiro dia do período", example = "2026-11-01")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicial,
            @Parameter(description = "Último dia do período, incluído na pesquisa", example = "2026-11-30")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFinal,
            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.ASC)
            Pageable pageable) {

        PaginaResponse<VendaResumoResponse> response =
                PaginaResponse.de(
                        vendaService.pesquisar(
                                status,
                                clienteId,
                                vendedorId,
                                dataInicial,
                                dataFinal,
                                pageable
                        ),
                        vendaMapper::toResumo
                );

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Adicionar item",
            description = "Inclui um produto ativo na venda aberta, guardando o preço atual "
                    + "do produto no item. Cada produto pode aparecer uma única vez."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Item adicionado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos, venda fechada, produto inativo ou repetido",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Venda ou produto não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/{id}/itens")
    public ResponseEntity<VendaResponse> adicionarItem(
            @Parameter(description = "Identificador da venda", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ItemVendaRequest request) {

        Venda venda = vendaService.adicionarItem(
                id,
                request.produtoId(),
                request.quantidade()
        );

        return ResponseEntity.ok(
                vendaMapper.toResponse(venda)
        );
    }

    @Operation(
            summary = "Remover item",
            description = "Remove um item de uma venda aberta."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Item removido"),
        @ApiResponse(
                responseCode = "400",
                description = "Venda fechada ou item de outra venda",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Venda não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @DeleteMapping("/{vendaId}/itens/{itemId}")
    public ResponseEntity<VendaResponse> removerItem(
            @Parameter(description = "Identificador da venda", example = "1")
            @PathVariable Long vendaId,
            @Parameter(description = "Identificador do item", example = "1")
            @PathVariable Long itemId) {

        Venda venda = vendaService.removerItem(vendaId, itemId);

        return ResponseEntity.ok(
                vendaMapper.toResponse(venda)
        );
    }

    @Operation(
            summary = "Finalizar venda",
            description = "Bloqueia os produtos em ordem determinística, baixa o estoque de "
                    + "todos os itens e finaliza a venda na mesma transação. Se algum item "
                    + "não puder ser baixado, nada é alterado."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Venda finalizada"),
        @ApiResponse(
                responseCode = "400",
                description = "Venda vazia ou fechada, produto inativo ou saldo insuficiente",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Venda não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/{id}/finalizacao")
    public ResponseEntity<VendaResponse> finalizar(
            @Parameter(description = "Identificador da venda", example = "1")
            @PathVariable Long id) {

        Venda venda = vendaService.finalizar(id);

        return ResponseEntity.ok(
                vendaMapper.toResponse(venda)
        );
    }

    @Operation(
            summary = "Cancelar venda",
            description = "Cancela uma venda aberta, sem alterar o estoque."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Venda cancelada"),
        @ApiResponse(
                responseCode = "400",
                description = "Venda não está aberta",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Venda não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/{id}/cancelamento")
    public ResponseEntity<VendaResponse> cancelar(
            @Parameter(description = "Identificador da venda", example = "1")
            @PathVariable Long id) {

        Venda venda = vendaService.cancelar(id);

        return ResponseEntity.ok(
                vendaMapper.toResponse(venda)
        );
    }
}
