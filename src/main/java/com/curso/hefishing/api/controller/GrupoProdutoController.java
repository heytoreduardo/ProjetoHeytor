package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.GrupoProdutoAtualizacaoRequest;
import com.curso.hefishing.api.dto.GrupoProdutoRequest;
import com.curso.hefishing.api.dto.GrupoProdutoResponse;
import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.dto.StatusRequest;
import com.curso.hefishing.api.mapper.GrupoProdutoMapper;
import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.service.GrupoProdutoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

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

    @GetMapping("/{id}")
    public ResponseEntity<GrupoProdutoResponse> buscarPorId(
            @PathVariable Long id) {

        GrupoProduto grupo = grupoProdutoService.buscarPorId(id);

        return ResponseEntity.ok(
                grupoProdutoMapper.toResponse(grupo)
        );
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<GrupoProdutoResponse>> pesquisar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) Status status,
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

    @PutMapping("/{id}")
    public ResponseEntity<GrupoProdutoResponse> alterar(
            @PathVariable Long id,
            @Valid @RequestBody GrupoProdutoAtualizacaoRequest request) {

        GrupoProduto grupo = grupoProdutoService.alterar(id, request.nome());

        return ResponseEntity.ok(
                grupoProdutoMapper.toResponse(grupo)
        );
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<GrupoProdutoResponse> alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {

        GrupoProduto grupo =
                grupoProdutoService.alterarStatus(id, request.status());

        return ResponseEntity.ok(
                grupoProdutoMapper.toResponse(grupo)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {

        grupoProdutoService.excluir(id);

        return ResponseEntity.noContent().build();
    }
}
