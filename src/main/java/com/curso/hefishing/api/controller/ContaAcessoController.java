package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.AlterarSenhaRequest;
import com.curso.hefishing.api.dto.ContaAcessoRequest;
import com.curso.hefishing.api.dto.ContaAcessoResponse;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.ContaAcessoMapper;
import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.service.ContaAcessoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Contas de acesso", description = "Credenciais de acesso à API, separadas dos papéis da pessoa")
@RestController
@RequestMapping("/api/contas-acesso")
public class ContaAcessoController {

    private final ContaAcessoService contaAcessoService;
    private final ContaAcessoMapper contaAcessoMapper;

    public ContaAcessoController(
            ContaAcessoService contaAcessoService,
            ContaAcessoMapper contaAcessoMapper) {
        this.contaAcessoService = contaAcessoService;
        this.contaAcessoMapper = contaAcessoMapper;
    }

    @Operation(
            summary = "Cadastrar conta de acesso",
            description = "Cria a conta de uma pessoa ativa com perfil OPERADOR. A senha é "
                    + "guardada somente como hash BCrypt. Rota pública apenas para criar a "
                    + "primeira conta."
    )
    @SecurityRequirements
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Conta cadastrada"),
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
                description = "Pessoa já possui conta ou login já cadastrado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping
    public ResponseEntity<ContaAcessoResponse> cadastrar(
            @Valid @RequestBody ContaAcessoRequest request) {

        ContaAcesso salva = contaAcessoService.cadastrar(
                request.pessoaId(),
                request.login(),
                request.senha()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(contaAcessoMapper.toResponse(salva));
    }

    @Operation(
            summary = "Consultar a própria conta",
            description = "Devolve a conta da identidade autenticada, sem senha nem hash."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Conta encontrada"),
        @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida")
    })
    @GetMapping("/me")
    public ResponseEntity<ContaAcessoResponse> consultarPropriaConta(
            Authentication authentication) {

        ContaAcesso conta = contaAcessoService.buscarPorLogin(
                authentication.getName()
        );

        return ResponseEntity.ok(
                contaAcessoMapper.toResponse(conta)
        );
    }

    @Operation(
            summary = "Alterar a própria senha",
            description = "Exige a senha atual e uma nova senha diferente, com 12 a 72 bytes."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Senha alterada"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos ou senha atual incorreta",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida")
    })
    @PutMapping("/me/senha")
    public ResponseEntity<Void> alterarSenha(
            Authentication authentication,
            @Valid @RequestBody AlterarSenhaRequest request) {

        contaAcessoService.alterarSenha(
                authentication.getName(),
                request.senhaAtual(),
                request.novaSenha()
        );

        return ResponseEntity.noContent().build();
    }
}
