package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.EventoSegurancaResponse;
import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.exception.ApiError;
import com.curso.hefishing.api.mapper.EventoSegurancaMapper;
import com.curso.hefishing.domain.TipoEventoSeguranca;
import com.curso.hefishing.service.AuditoriaSegurancaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auditoria de segurança", description = "Consulta dos eventos de segurança da autenticação")
@RestController
@RequestMapping("/api/auditoria-seguranca")
public class AuditoriaSegurancaController {

    private final AuditoriaSegurancaService auditoriaService;
    private final EventoSegurancaMapper eventoMapper;

    public AuditoriaSegurancaController(
            AuditoriaSegurancaService auditoriaService,
            EventoSegurancaMapper eventoMapper) {
        this.auditoriaService = auditoriaService;
        this.eventoMapper = eventoMapper;
    }

    @Operation(
            summary = "Consultar eventos de segurança",
            description = "Lista os eventos do mais recente para o mais antigo, com filtro opcional "
                    + "por tipo. Exige perfil ADMINISTRADOR. Paginação por page (iniciado em "
                    + "zero), size (padrão 20, máximo 100) e sort. Ordena por id, tipo ou "
                    + "ocorridoEm. O hash do login usado na correlação não é exposto."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de eventos"),
        @ApiResponse(
                responseCode = "400",
                description = "Parâmetros de paginação ou ordenação inválidos",
                content = @Content(schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida"),
        @ApiResponse(responseCode = "403", description = "Perfil sem permissão")
    })
    @GetMapping
    public ResponseEntity<PaginaResponse<EventoSegurancaResponse>> consultar(
            @Parameter(description = "Tipo do evento", example = "LOGIN_FALHA")
            @RequestParam(required = false) TipoEventoSeguranca tipo,
            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = {"ocorridoEm", "id"},
                    direction = Sort.Direction.DESC)
            Pageable pageable) {

        PaginaResponse<EventoSegurancaResponse> response =
                PaginaResponse.de(
                        auditoriaService.consultar(tipo, pageable),
                        eventoMapper::toResponse
                );

        return ResponseEntity.ok(response);
    }
}
