package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.FornecedorRequest;
import com.curso.hefishing.api.dto.FornecedorResponse;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.FornecedorMapper;
import com.curso.hefishing.domain.Fornecedor;
import com.curso.hefishing.service.FornecedorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@Tag(name = "Fornecedores", description = "Cadastro e consulta de fornecedores")
@RestController
@RequestMapping("/api/fornecedores")
public class FornecedorController {

    private final FornecedorService fornecedorService;
    private final FornecedorMapper fornecedorMapper;

    public FornecedorController(
            FornecedorService fornecedorService,
            FornecedorMapper fornecedorMapper) {
        this.fornecedorService = fornecedorService;
        this.fornecedorMapper = fornecedorMapper;
    }

    @Operation(
            summary = "Cadastrar fornecedor",
            description = "Cria um fornecedor ativo identificado por CNPJ único."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Fornecedor cadastrado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "409",
                description = "CNPJ já cadastrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping
    public ResponseEntity<FornecedorResponse> cadastrar(
            @Valid @RequestBody FornecedorRequest request) {

        Fornecedor fornecedor = fornecedorMapper.toEntity(request);

        Fornecedor salvo = fornecedorService.cadastrar(fornecedor);

        FornecedorResponse response =
                fornecedorMapper.toResponse(salvo);

        URI location = URI.create(
                "/api/fornecedores/" + salvo.getId()
        );

        return ResponseEntity.created(location).body(response);
    }

    @Operation(summary = "Consultar fornecedor por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Fornecedor encontrado"),
        @ApiResponse(
                responseCode = "404",
                description = "Fornecedor não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<FornecedorResponse> buscarPorId(
            @Parameter(description = "Identificador do fornecedor", example = "1")
            @PathVariable Long id) {

        Fornecedor fornecedor = fornecedorService.buscarPorId(id);

        return ResponseEntity.ok(
                fornecedorMapper.toResponse(fornecedor)
        );
    }

    @Operation(summary = "Listar fornecedores")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Fornecedores listados")
    })
    @GetMapping
    public ResponseEntity<List<FornecedorResponse>> listar() {

        List<FornecedorResponse> response =
                fornecedorService.listar()
                        .stream()
                        .map(fornecedorMapper::toResponse)
                        .toList();

        return ResponseEntity.ok(response);
    }
}
