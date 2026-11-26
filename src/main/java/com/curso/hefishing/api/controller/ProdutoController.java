package com.curso.hefishing.api.controller;

import com.curso.hefishing.api.dto.MovimentacaoEstoqueRequest;
import com.curso.hefishing.api.dto.PaginaResponse;
import com.curso.hefishing.api.dto.ProdutoAtualizacaoRequest;
import com.curso.hefishing.api.dto.ProdutoRequest;
import com.curso.hefishing.api.dto.ProdutoResponse;
import com.curso.hefishing.api.dto.StatusRequest;
import com.curso.hefishing.api.mapper.ProdutoMapper;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.service.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;
    private final ProdutoMapper produtoMapper;

    public ProdutoController(
            ProdutoService produtoService,
            ProdutoMapper produtoMapper) {
        this.produtoService = produtoService;
        this.produtoMapper = produtoMapper;
    }

    @PostMapping
    public ResponseEntity<ProdutoResponse> cadastrar(
            @Valid @RequestBody ProdutoRequest request) {

        Produto produto = produtoMapper.toEntity(request);

        Produto salvo = produtoService.cadastrar(
                produto,
                request.grupoId(),
                request.fornecedorId()
        );

        ProdutoResponse response =
                produtoMapper.toResponse(salvo);

        URI location = URI.create(
                "/api/produtos/" + salvo.getId()
        );

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> buscarPorId(
            @PathVariable Long id) {

        Produto produto = produtoService.buscarPorId(id);

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<ProdutoResponse>> pesquisar(
            @RequestParam(required = false) String descricao,
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) Long grupoId,
            @RequestParam(required = false) Long fornecedorId,
            @RequestParam(required = false) Boolean abaixoEstoqueMinimo,
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.ASC)
            Pageable pageable) {

        PaginaResponse<ProdutoResponse> response =
                PaginaResponse.de(
                        produtoService.pesquisar(
                                descricao,
                                status,
                                grupoId,
                                fornecedorId,
                                abaixoEstoqueMinimo,
                                pageable
                        ),
                        produtoMapper::toResponse
                );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProdutoResponse> alterar(
            @PathVariable Long id,
            @Valid @RequestBody ProdutoAtualizacaoRequest request) {

        Produto produto = produtoService.alterar(
                id,
                request.descricao(),
                request.valorUnitario(),
                request.estoqueMinimo(),
                request.grupoId(),
                request.fornecedorId()
        );

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ProdutoResponse> alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {

        Produto produto = produtoService.alterarStatus(id, request.status());

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @PostMapping("/{id}/estoque/entradas")
    public ResponseEntity<ProdutoResponse> receberEstoque(
            @PathVariable Long id,
            @Valid @RequestBody MovimentacaoEstoqueRequest request) {

        Produto produto =
                produtoService.receberEstoque(id, request.quantidade());

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @PostMapping("/{id}/estoque/saidas")
    public ResponseEntity<ProdutoResponse> retirarEstoque(
            @PathVariable Long id,
            @Valid @RequestBody MovimentacaoEstoqueRequest request) {

        Produto produto =
                produtoService.retirarEstoque(id, request.quantidade());

        return ResponseEntity.ok(
                produtoMapper.toResponse(produto)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {

        produtoService.excluir(id);

        return ResponseEntity.noContent().build();
    }
}
