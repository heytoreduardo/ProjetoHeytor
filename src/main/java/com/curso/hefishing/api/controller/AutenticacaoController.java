package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.LoginRequest;
import com.curso.hefishing.api.dto.RefreshTokenRequest;
import com.curso.hefishing.api.dto.TokenResponse;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.service.AutenticacaoService;
import com.curso.hefishing.service.TokensAutenticacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação", description = "Emissão, renovação e encerramento da sessão da API")
@RestController
@RequestMapping("/api/autenticacao")
public class AutenticacaoController {

    private final AutenticacaoService autenticacaoService;

    public AutenticacaoController(AutenticacaoService autenticacaoService) {
        this.autenticacaoService = autenticacaoService;
    }

    @Operation(
            summary = "Autenticar e obter tokens",
            description = "Valida login e senha e emite um JWT com validade de 30 minutos, "
                    + "enviado depois no cabeçalho Authorization como Bearer, e um refresh token "
                    + "opaco de uso único para renovar a sessão. Falhas consecutivas do mesmo "
                    + "login provocam um bloqueio temporário, com a mesma resposta 401."
    )
    @SecurityRequirements
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tokens emitidos"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "401",
                description = "Login ou senha inválidos, conta bloqueada, pessoa inativa ou "
                        + "bloqueio temporário por falhas consecutivas",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        return ResponseEntity.ok(paraResposta(autenticacaoService.autenticar(
                request.login(),
                request.senha(),
                httpRequest.getRemoteAddr()
        )));
    }

    @Operation(
            summary = "Renovar tokens",
            description = "Troca o refresh token por um novo par de tokens. O refresh token "
                    + "apresentado deixa de valer, e a reutilização de um token já usado "
                    + "revoga toda a sessão."
    )
    @SecurityRequirements
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tokens renovados"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
                responseCode = "401",
                description = "Refresh token inválido, expirado ou revogado",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> renovar(
            @Valid @RequestBody RefreshTokenRequest request) {

        return ResponseEntity.ok(paraResposta(
                autenticacaoService.renovar(request.refreshToken())
        ));
    }

    @Operation(
            summary = "Encerrar a sessão atual",
            description = "Revoga a sessão do refresh token informado. A resposta é a mesma "
                    + "para um token desconhecido, e o JWT já emitido vale até expirar."
    )
    @SecurityRequirements
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Sessão encerrada"),
        @ApiResponse(
                responseCode = "400",
                description = "Dados inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> encerrar(
            @Valid @RequestBody RefreshTokenRequest request) {

        autenticacaoService.encerrar(request.refreshToken());

        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Encerrar todas as sessões da conta",
            description = "Revoga todas as sessões ativas da conta autenticada."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Sessões encerradas"),
        @ApiResponse(
                responseCode = "401",
                description = "Token ausente ou inválido",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping("/logout-todos")
    public ResponseEntity<Void> encerrarTodas(Authentication authentication) {

        autenticacaoService.encerrarTodas(authentication.getName());

        return ResponseEntity.noContent().build();
    }

    private TokenResponse paraResposta(TokensAutenticacao tokens) {
        return new TokenResponse(
                tokens.acesso().valor(),
                "Bearer",
                tokens.acesso().duracaoSegundos(),
                tokens.acesso().expiraEm(),
                tokens.refreshToken(),
                tokens.refreshTokenExpiraEm()
        );
    }
}
