package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.dto.PessoaRequest;
import com.curso.hefishing.api.dto.PessoaResponse;
import com.curso.hefishing.api.dto.StatusRequest;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.PessoaMapper;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.service.PessoaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@Tag(name = "Pessoas", description = "Cadastro e consulta da identidade de clientes e colaboradores")
@RestController
@RequestMapping("/api/pessoas")
public class PessoaController {

    private final PessoaService pessoaService;
    private final PessoaMapper pessoaMapper;

    public PessoaController(
            PessoaService pessoaService,
            PessoaMapper pessoaMapper) {
        this.pessoaService = pessoaService;
        this.pessoaMapper = pessoaMapper;
    }

    @Operation(
            summary = "Cadastrar pessoa",
            description = "Cria uma pessoa ativa com CPF válido e e-mail únicos. Rota pública para "
                    + "permitir a criação da primeira conta de acesso."
    )
    @SecurityRequirements
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Pessoa cadastrada"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "CPF ou e-mail já cadastrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping
    public ResponseEntity<PessoaResponse> cadastrar(
            @Valid @RequestBody PessoaRequest request) {

        Pessoa pessoa = pessoaMapper.toEntity(request);

        Pessoa salva = pessoaService.cadastrar(pessoa);

        PessoaResponse response =
                pessoaMapper.toResponse(salva);

        URI location = URI.create(
                "/api/pessoas/" + salva.getId()
        );

        return ResponseEntity.created(location).body(response);
    }

    @Operation(summary = "Consultar pessoa por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Pessoa encontrada"),
        @ApiResponse(
                responseCode = "404",
                description = "Pessoa não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<PessoaResponse> buscarPorId(
            @Parameter(description = "Identificador da pessoa", example = "1")
            @PathVariable Long id) {

        Pessoa pessoa = pessoaService.buscarPorId(id);

        return ResponseEntity.ok(
                pessoaMapper.toResponse(pessoa)
        );
    }

    @Operation(
            summary = "Pesquisar pessoas",
            description = "Filtros opcionais e combináveis. Paginação por page (iniciado em "
                    + "zero), size (padrão 20, máximo 100) e sort, por exemplo "
                    + "sort=nome,asc. Ordena por id, nome, email, cpf, dataCadastro ou "
                    + "status."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de pessoas"),
        @ApiResponse(
                responseCode = "400",
                description = "Parâmetros de paginação ou ordenação inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping
    public ResponseEntity<PaginaResponse<PessoaResponse>> pesquisar(
            @Parameter(description = "Trecho do nome, sem diferenciar maiúsculas", example = "carlos")
            @RequestParam(required = false) String nome,
            @Parameter(description = "CPF com 11 dígitos", example = "52998224725")
            @RequestParam(required = false) String cpf,
            @Parameter(description = "Situação da pessoa", example = "ATIVO")
            @RequestParam(required = false) Status status,
            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.ASC)
            Pageable pageable) {

        PaginaResponse<PessoaResponse> response =
                PaginaResponse.de(
                        pessoaService.pesquisar(nome, cpf, status, pageable),
                        pessoaMapper::toResponse
                );

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Alterar pessoa",
            description = "Substitui nome, e-mail e CPF. Data de cadastro e status possuem "
                    + "regras próprias."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Pessoa alterada"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Pessoa não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "CPF ou e-mail já cadastrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}")
    public ResponseEntity<PessoaResponse> alterar(
            @Parameter(description = "Identificador da pessoa", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody PessoaRequest request) {

        Pessoa pessoa = pessoaService.alterar(
                id,
                request.nome(),
                request.email(),
                request.cpf()
        );

        return ResponseEntity.ok(
                pessoaMapper.toResponse(pessoa)
        );
    }

    @Operation(
            summary = "Alterar status da pessoa",
            description = "Ativa ou inativa a pessoa sem apagar seu histórico."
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
                description = "Pessoa não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}/status")
    public ResponseEntity<PessoaResponse> alterarStatus(
            @Parameter(description = "Identificador da pessoa", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {

        Pessoa pessoa = pessoaService.alterarStatus(id, request.status());

        return ResponseEntity.ok(
                pessoaMapper.toResponse(pessoa)
        );
    }
}
