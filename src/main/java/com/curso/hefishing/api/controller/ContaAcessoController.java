package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.AlterarSenhaRequest;
import com.curso.hefishing.api.dto.ContaAcessoRequest;
import com.curso.hefishing.api.dto.ContaAcessoResponse;
import com.curso.hefishing.api.dto.PerfisContaAcessoRequest;
import com.curso.hefishing.api.dto.StatusContaAcessoRequest;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.ContaAcessoMapper;
import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.service.ContaAcessoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
                    + "guardada somente como hash BCrypt. Exige perfil ADMINISTRADOR."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Conta cadastrada"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos ou pessoa inativa",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida"),
        @ApiResponse(responseCode = "403", description = "Perfil sem permissão"),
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
            Authentication authentication,
            @Valid @RequestBody ContaAcessoRequest request) {

        ContaAcesso salva = contaAcessoService.cadastrar(
                request.pessoaId(),
                request.login(),
                request.senha(),
                authentication.getName()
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

    @Operation(
            summary = "Alterar perfis da conta",
            description = "Substitui os perfis da conta. Exige perfil ADMINISTRADOR. "
                    + "O administrador não remove o próprio perfil administrativo e o "
                    + "sistema mantém ao menos um administrador ativo. Tokens já emitidos "
                    + "não mudam."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Perfis alterados"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos ou regra administrativa violada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida"),
        @ApiResponse(responseCode = "403", description = "Perfil sem permissão"),
        @ApiResponse(
                responseCode = "404",
                description = "Conta não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}/perfis")
    public ResponseEntity<ContaAcessoResponse> alterarPerfis(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody PerfisContaAcessoRequest request) {

        ContaAcesso conta = contaAcessoService.alterarPerfis(
                id,
                request.perfis(),
                authentication.getName()
        );

        return ResponseEntity.ok(contaAcessoMapper.toResponse(conta));
    }

    @Operation(
            summary = "Alterar status da conta",
            description = "Ativa ou bloqueia a conta. Exige perfil ADMINISTRADOR. "
                    + "O administrador não bloqueia a própria conta nem o último "
                    + "administrador ativo."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status alterado"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos ou regra administrativa violada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida"),
        @ApiResponse(responseCode = "403", description = "Perfil sem permissão"),
        @ApiResponse(
                responseCode = "404",
                description = "Conta não encontrada",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PutMapping("/{id}/status")
    public ResponseEntity<ContaAcessoResponse> alterarStatus(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody StatusContaAcessoRequest request) {

        ContaAcesso conta = contaAcessoService.alterarStatus(
                id,
                request.status(),
                authentication.getName()
        );

        return ResponseEntity.ok(contaAcessoMapper.toResponse(conta));
    }
}
