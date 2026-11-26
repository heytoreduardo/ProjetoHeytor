package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.GrupoProdutoAtualizacaoRequest;
import com.curso.hefishing.api.dto.GrupoProdutoRequest;
import com.curso.hefishing.api.dto.GrupoProdutoResponse;
import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.dto.StatusRequest;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.GrupoProdutoMapper;
import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.service.GrupoProdutoService;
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

@Tag(
        name = "Grupos de produtos",
        description = "Cadastro, consulta e organização de grupos de produtos"
)
@RestController
@RequestMapping("/api/grupos-produtos")
public class GrupoProdutoController {

    private final GrupoProdutoService grupoProdutoService;
    private final GrupoProdutoMapper grupoProdutoMapper;

    public GrupoProdutoController(
            GrupoProdutoService grupoProdutoService,
            GrupoProdutoMapper grupoProdutoMapper) {
        this.grupoProdutoService = grupoProdutoService;
        this.grupoProdutoMapper = grupoProdutoMapper;
    }

    @Operation(
            summary = "Cadastrar grupo",
            description = "Cria um grupo ativo com nome único, sem diferenciar maiúsculas "
                    + "de minúsculas."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Grupo cadastrado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "Nome de grupo já utilizado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping
    public ResponseEntity<GrupoProdutoResponse> cadastrar(
            @Valid @RequestBody GrupoProdutoRequest request) {

        GrupoProduto grupo = grupoProdutoMapper.toEntity(request);

        GrupoProduto salvo = grupoProdutoService.cadastrar(grupo);

        GrupoProdutoResponse response =
                grupoProdutoMapper.toResponse(salvo);

        URI location = URI.create(
                "/api/grupos-produtos/" + salvo.getId()
        );

        return ResponseEntity.created(location).body(response);
    }

    @Operation(
            summary = "Consultar grupo por ID",
            description = "Retorna a representação completa do grupo."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Grupo encontrado"),
        @ApiResponse(
                responseCode = "404",
                description = "Grupo não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<GrupoProdutoResponse> buscarPorId(
            @Parameter(description = "Identificador do grupo", example = "1")
            @PathVariable Long id) {

        GrupoProduto grupo = grupoProdutoService.buscarPorId(id);

        return ResponseEntity.ok(
                grupoProdutoMapper.toResponse(grupo)
        );
    }

    @Operation(
            summary = "Pesquisar grupos",
            description = "Filtros opcionais e combináveis. Paginação por page (iniciado em "
                    + "zero), size (padrão 20, máximo 100) e sort, por exemplo "
                    + "sort=nome,asc. Ordena por id, nome ou status."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de grupos"),
        @ApiResponse(
                responseCode = "400",
                description = "Parâmetros de paginação ou ordenação inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping
    public ResponseEntity<PaginaResponse<GrupoProdutoResponse>> pesquisar(
            @Parameter(description = "Trecho do nome, sem diferenciar maiúsculas", example = "iscas")
            @RequestParam(required = false) String nome,
            @Parameter(description = "Situação do grupo", example = "ATIVO")
            @RequestParam(required = false) Status status,
            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.ASC)
            Pageable pageable) {

        PaginaResponse<GrupoProdutoResponse> response =
                PaginaResponse.de(
                        grupoProdutoService.pesquisar(nome, status, pageable),
                        grupoProdutoMapper::toResponse
                );

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Alterar grupo",
            description = "Substitui o nome do grupo. O status possui fluxo próprio."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Grupo alterado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Grupo não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "Nome de grupo já utilizado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}")
    public ResponseEntity<GrupoProdutoResponse> alterar(
            @Parameter(description = "Identificador do grupo", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody GrupoProdutoAtualizacaoRequest request) {

        GrupoProduto grupo = grupoProdutoService.alterar(id, request.nome());

        return ResponseEntity.ok(
                grupoProdutoMapper.toResponse(grupo)
        );
    }

    @Operation(
            summary = "Alterar status do grupo",
            description = "Ativa ou inativa o grupo."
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
                description = "Grupo não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}/status")
    public ResponseEntity<GrupoProdutoResponse> alterarStatus(
            @Parameter(description = "Identificador do grupo", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {

        GrupoProduto grupo =
                grupoProdutoService.alterarStatus(id, request.status());

        return ResponseEntity.ok(
                grupoProdutoMapper.toResponse(grupo)
        );
    }

    @Operation(
            summary = "Excluir grupo",
            description = "Exclui fisicamente somente quando nenhum produto utiliza o "
                    + "grupo."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Grupo excluído"),
        @ApiResponse(
                responseCode = "404",
                description = "Grupo não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "Grupo possui produtos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(
            @Parameter(description = "Identificador do grupo", example = "1")
            @PathVariable Long id) {

        grupoProdutoService.excluir(id);

        return ResponseEntity.noContent().build();
    }
}
