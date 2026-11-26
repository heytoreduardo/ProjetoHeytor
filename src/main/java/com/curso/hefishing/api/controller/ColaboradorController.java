package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.ColaboradorAtualizacaoRequest;
import com.curso.hefishing.api.dto.ColaboradorRequest;
import com.curso.hefishing.api.dto.ColaboradorResponse;
import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.ColaboradorMapper;
import com.curso.hefishing.domain.Colaborador;
import com.curso.hefishing.domain.FuncaoColaborador;
import com.curso.hefishing.service.ColaboradorService;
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

@Tag(name = "Colaboradores", description = "Vínculo profissional assumido por uma pessoa")
@RestController
@RequestMapping("/api/colaboradores")
public class ColaboradorController {

    private final ColaboradorService colaboradorService;
    private final ColaboradorMapper colaboradorMapper;

    public ColaboradorController(
            ColaboradorService colaboradorService,
            ColaboradorMapper colaboradorMapper) {
        this.colaboradorService = colaboradorService;
        this.colaboradorMapper = colaboradorMapper;
    }

    @Operation(
            summary = "Cadastrar colaborador",
            description = "Cria o vínculo profissional de uma pessoa ativa, com matrícula "
                    + "única, função e data de admissão."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Colaborador cadastrado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos ou pessoa inativa",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Pessoa não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "Pessoa já é colaboradora ou matrícula já utilizada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping
    public ResponseEntity<ColaboradorResponse> cadastrar(
            @Valid @RequestBody ColaboradorRequest request) {

        Colaborador salvo = colaboradorService.cadastrar(
                request.pessoaId(),
                request.matricula(),
                request.funcao(),
                request.dataAdmissao()
        );

        ColaboradorResponse response =
                colaboradorMapper.toResponse(salvo);

        URI location = URI.create(
                "/api/colaboradores/" + salvo.getId()
        );

        return ResponseEntity.created(location).body(response);
    }

    @Operation(summary = "Consultar colaborador por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Colaborador encontrado"),
        @ApiResponse(
                responseCode = "404",
                description = "Colaborador não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<ColaboradorResponse> buscarPorId(
            @Parameter(description = "Identificador do colaborador", example = "1")
            @PathVariable Long id) {

        Colaborador colaborador = colaboradorService.buscarPorId(id);

        return ResponseEntity.ok(
                colaboradorMapper.toResponse(colaborador)
        );
    }

    @Operation(
            summary = "Pesquisar colaboradores",
            description = "Filtros opcionais e combináveis. Paginação por page (iniciado em "
                    + "zero), size (padrão 20, máximo 100) e sort. Ordena por id, matricula, "
                    + "funcao, dataAdmissao ou pessoa.nome."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de colaboradores"),
        @ApiResponse(
                responseCode = "400",
                description = "Parâmetros de paginação ou ordenação inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping
    public ResponseEntity<PaginaResponse<ColaboradorResponse>> pesquisar(
            @Parameter(description = "Trecho do nome da pessoa, sem diferenciar maiúsculas", example = "bruno")
            @RequestParam(required = false) String nome,
            @Parameter(description = "Função do colaborador", example = "VENDEDOR")
            @RequestParam(required = false) FuncaoColaborador funcao,
            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.ASC)
            Pageable pageable) {

        PaginaResponse<ColaboradorResponse> response =
                PaginaResponse.de(
                        colaboradorService.pesquisar(nome, funcao, pageable),
                        colaboradorMapper::toResponse
                );

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Alterar colaborador",
            description = "Substitui matrícula e função. Pessoa e data de admissão não são "
                    + "alteradas."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Colaborador alterado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Colaborador não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "Matrícula já utilizada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}")
    public ResponseEntity<ColaboradorResponse> alterar(
            @Parameter(description = "Identificador do colaborador", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ColaboradorAtualizacaoRequest request) {

        Colaborador colaborador = colaboradorService.alterar(
                id,
                request.matricula(),
                request.funcao()
        );

        return ResponseEntity.ok(
                colaboradorMapper.toResponse(colaborador)
        );
    }
}
