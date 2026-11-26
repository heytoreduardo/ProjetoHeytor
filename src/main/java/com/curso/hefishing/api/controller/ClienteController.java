package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.ClienteAtualizacaoRequest;
import com.curso.hefishing.api.dto.ClienteRequest;
import com.curso.hefishing.api.dto.ClienteResponse;
import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.ClienteMapper;
import com.curso.hefishing.domain.Cliente;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.service.ClienteService;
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

@Tag(name = "Clientes", description = "Papel de cliente assumido por uma pessoa")
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;
    private final ClienteMapper clienteMapper;

    public ClienteController(
            ClienteService clienteService,
            ClienteMapper clienteMapper) {
        this.clienteService = clienteService;
        this.clienteMapper = clienteMapper;
    }

    @Operation(
            summary = "Cadastrar cliente",
            description = "Associa o papel de cliente a uma pessoa ativa. Cada pessoa pode "
                    + "ter um único cadastro de cliente."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Cliente cadastrado"),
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
                description = "Pessoa já possui cadastro de cliente",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping
    public ResponseEntity<ClienteResponse> cadastrar(
            @Valid @RequestBody ClienteRequest request) {

        Cliente salvo = clienteService.cadastrar(
                request.pessoaId(),
                request.telefone()
        );

        ClienteResponse response =
                clienteMapper.toResponse(salvo);

        URI location = URI.create(
                "/api/clientes/" + salvo.getId()
        );

        return ResponseEntity.created(location).body(response);
    }

    @Operation(summary = "Consultar cliente por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
        @ApiResponse(
                responseCode = "404",
                description = "Cliente não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> buscarPorId(
            @Parameter(description = "Identificador do cliente", example = "1")
            @PathVariable Long id) {

        Cliente cliente = clienteService.buscarPorId(id);

        return ResponseEntity.ok(
                clienteMapper.toResponse(cliente)
        );
    }

    @Operation(
            summary = "Pesquisar clientes",
            description = "Filtros opcionais e combináveis. Paginação por page (iniciado em "
                    + "zero), size (padrão 20, máximo 100) e sort. Ordena por id, telefone "
                    + "ou pessoa.nome."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de clientes"),
        @ApiResponse(
                responseCode = "400",
                description = "Parâmetros de paginação ou ordenação inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @GetMapping
    public ResponseEntity<PaginaResponse<ClienteResponse>> pesquisar(
            @Parameter(description = "Trecho do nome da pessoa, sem diferenciar maiúsculas", example = "carlos")
            @RequestParam(required = false) String nome,
            @Parameter(description = "Situação da pessoa", example = "ATIVO")
            @RequestParam(required = false) Status status,
            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.ASC)
            Pageable pageable) {

        PaginaResponse<ClienteResponse> response =
                PaginaResponse.de(
                        clienteService.pesquisar(nome, status, pageable),
                        clienteMapper::toResponse
                );

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Alterar cliente",
            description = "Substitui o telefone. A pessoa associada não pode ser trocada."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cliente alterado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Cliente não encontrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}")
    public ResponseEntity<ClienteResponse> alterar(
            @Parameter(description = "Identificador do cliente", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ClienteAtualizacaoRequest request) {

        Cliente cliente = clienteService.alterar(id, request.telefone());

        return ResponseEntity.ok(
                clienteMapper.toResponse(cliente)
        );
    }
}
