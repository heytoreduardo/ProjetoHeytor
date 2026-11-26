package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.MovimentacaoEstoqueRequest;
import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.dto.ProdutoAtualizacaoRequest;
import com.curso.hefishing.api.dto.ProdutoRequest;
import com.curso.hefishing.api.dto.ProdutoResponse;
import com.curso.hefishing.api.dto.StatusRequest;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.ProdutoMapper;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.service.ProdutoService;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@Tag(name = "Produtos", description = "Cadastro, consulta e movimentação de estoque de produtos")
@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;
    private final ProdutoMapper produtoMapper;

    public ProdutoController(
            ProdutoService produtoService,
            ProdutoMapper produtoMapper) {
        this.produtoService = produtoService;
        this.produtoMapper = produtoMapper;
    }

    @Operation(
            summary = "Cadastrar produto",
            description = "Cria um produto ativo associado a um grupo e, opcionalmente, a "
                    + "um fornecedor."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Produto cadastrado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Grupo ou fornecedor não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "Código de barras já utilizado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping
    public ResponseEntity<ProdutoResponse> cadastrar(
            @Valid @RequestBody ProdutoRequest request) {

        Produto produto = produtoMapper.toEntity(request);

        Produto salvo = produtoService.cadastrar(
                produto,
                request.grupoId(),
                request.fornecedorId()
        );

        ProdutoResponse response =
                produtoMapper.toResponse(salvo);

        URI location = URI.create(
                "/api/produtos/" + salvo.getId()
        );

        return ResponseEntity.created(location).body(response);
    }

    @Operation(
            summary = "Consultar produto por ID",
            description = "Retorna a representação completa usada na visualização e na tela "
                    + "de alteração."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Produto encontrado"),
        @ApiResponse(
                responseCode = "404",
                description = "Produto não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> buscarPorId(
            @Parameter(description = "Identificador do produto", example = "1")
            @PathVariable Long id) {

        Produto produto = produtoService.buscarPorId(id);

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @Operation(
            summary = "Pesquisar produtos",
            description = "Filtros opcionais e combináveis. Paginação por page (iniciado em "
                    + "zero), size (padrão 20, máximo 100) e sort, por exemplo "
                    + "sort=descricao,asc. Ordena por id, codigoBarras, descricao, "
                    + "saldoEstoque, valorUnitario, estoqueMinimo, dataCadastro ou "
                    + "status."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de produtos"),
        @ApiResponse(
                responseCode = "400",
                description = "Parâmetros de paginação ou ordenação inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping
    public ResponseEntity<PaginaResponse<ProdutoResponse>> pesquisar(
            @Parameter(description = "Trecho da descrição, sem diferenciar maiúsculas", example = "vara")
            @RequestParam(required = false) String descricao,
            @Parameter(description = "Situação do produto", example = "ATIVO")
            @RequestParam(required = false) Status status,
            @Parameter(description = "Identificador do grupo", example = "1")
            @RequestParam(required = false) Long grupoId,
            @Parameter(description = "Identificador do fornecedor", example = "1")
            @RequestParam(required = false) Long fornecedorId,
            @Parameter(description = "Quando verdadeiro, somente produtos abaixo do estoque mínimo", example = "true")
            @RequestParam(required = false) Boolean abaixoEstoqueMinimo,
            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.ASC)
            Pageable pageable) {

        PaginaResponse<ProdutoResponse> response =
                PaginaResponse.de(
                        produtoService.pesquisar(
                                descricao,
                                status,
                                grupoId,
                                fornecedorId,
                                abaixoEstoqueMinimo,
                                pageable
                        ),
                        produtoMapper::toResponse
                );

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Alterar produto",
            description = "Substitui descrição, valor unitário, estoque mínimo, grupo e "
                    + "fornecedor. Código de barras, saldo e status possuem fluxos "
                    + "próprios."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Produto alterado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Produto, grupo ou fornecedor não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}")
    public ResponseEntity<ProdutoResponse> alterar(
            @Parameter(description = "Identificador do produto", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ProdutoAtualizacaoRequest request) {

        Produto produto = produtoService.alterar(
                id,
                request.descricao(),
                request.valorUnitario(),
                request.estoqueMinimo(),
                request.grupoId(),
                request.fornecedorId()
        );

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @Operation(
            summary = "Alterar status do produto",
            description = "Ativa ou inativa o produto."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status alterado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Produto não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}/status")
    public ResponseEntity<ProdutoResponse> alterarStatus(
            @Parameter(description = "Identificador do produto", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {

        Produto produto = produtoService.alterarStatus(id, request.status());

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @Operation(
            summary = "Receber estoque",
            description = "Bloqueia o produto e soma uma quantidade positiva ao saldo atual. "
                    + "Repetir a chamada repete o efeito."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Entrada registrada"),
        @ApiResponse(
                responseCode = "400",
                description = "Quantidade inválida",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Produto não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/{id}/estoque/entradas")
    public ResponseEntity<ProdutoResponse> receberEstoque(
            @Parameter(description = "Identificador do produto", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody MovimentacaoEstoqueRequest request) {

        Produto produto =
                produtoService.receberEstoque(id, request.quantidade());

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @Operation(
            summary = "Retirar estoque",
            description = "Bloqueia o produto e subtrai uma quantidade positiva do saldo "
                    + "atual, sem permitir saldo negativo. Repetir a chamada repete o efeito."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Saída registrada"),
        @ApiResponse(
                responseCode = "400",
                description = "Quantidade inválida ou maior que o saldo",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Produto não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/{id}/estoque/saidas")
    public ResponseEntity<ProdutoResponse> retirarEstoque(
            @Parameter(description = "Identificador do produto", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody MovimentacaoEstoqueRequest request) {

        Produto produto =
                produtoService.retirarEstoque(id, request.quantidade());

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @Operation(
            summary = "Excluir produto",
            description = "Exclui fisicamente o produto."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Produto excluído"),
        @ApiResponse(
                responseCode = "404",
                description = "Produto não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(
            @Parameter(description = "Identificador do produto", example = "1")
            @PathVariable Long id) {

        produtoService.excluir(id);

        return ResponseEntity.noContent().build();
    }
}
