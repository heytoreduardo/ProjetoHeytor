package com.curso.hefishing.service;

import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.repository.GrupoProdutoRepository;
import com.curso.hefishing.repository.ProdutoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

@Service
public class GrupoProdutoService {

    private final GrupoProdutoRepository grupoProdutoRepository;
    private final ProdutoRepository produtoRepository;

    public GrupoProdutoService(
            GrupoProdutoRepository grupoProdutoRepository,
            ProdutoRepository produtoRepository) {
        this.grupoProdutoRepository = grupoProdutoRepository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional
    public GrupoProduto cadastrar(GrupoProduto grupoProduto) {
        if (grupoProdutoRepository.existsByNomeIgnoreCase(grupoProduto.getNome())) {
            throw new RecursoDuplicadoException(
                    "Já existe um grupo de produto com o nome: " + grupoProduto.getNome()
            );
        }

        return grupoProdutoRepository.save(grupoProduto);
    }

    @Transactional(readOnly = true)
    public GrupoProduto buscarPorId(Long id) {
        return grupoProdutoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Grupo de produto não encontrado: " + id
                ));
    }

    @Transactional
    public GrupoProduto alterar(Long id, String nome) {
        String nomeNormalizado = nome == null ? null : nome.trim();

        if (grupoProdutoRepository.existsByNomeIgnoreCaseAndIdNot(
                nomeNormalizado, id)) {
            throw new RecursoDuplicadoException(
                    "Já existe um grupo de produto com o nome: " + nomeNormalizado
            );
        }

        GrupoProduto grupo = buscarPorId(id);
        grupo.alterarNome(nomeNormalizado);

        return grupo;
    }

    @Transactional
    public GrupoProduto alterarStatus(Long id, Status status) {
        GrupoProduto grupo = buscarPorId(id);

        if (status == Status.ATIVO) {
            grupo.ativar();
        } else {
            grupo.inativar();
        }

        return grupo;
    }

    @Transactional
    public void excluir(Long id) {
        GrupoProduto grupo = buscarPorId(id);

        if (produtoRepository.existsByGrupoId(id)) {
            throw new RecursoEmUsoException(
                    "Grupo de produto não pode ser excluído porque possui produtos"
            );
        }

        grupoProdutoRepository.delete(grupo);
        grupoProdutoRepository.flush();
    }

    @Transactional(readOnly = true)
    public Page<GrupoProduto> pesquisar(
            String nome,
            Status status,
            Pageable pageable) {

        validarOrdenacao(pageable, Set.of("id", "nome", "status"));

        Specification<GrupoProduto> filtros =
                (root, query, cb) -> cb.conjunction();

        if (nome != null && !nome.isBlank()) {
            String trecho = "%" + nome.trim().toLowerCase(Locale.ROOT) + "%";
            filtros = filtros.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("nome")), trecho));
        }

        if (status != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("status"), status));
        }

        return grupoProdutoRepository.findAll(filtros, pageable);
    }

    private void validarOrdenacao(
            Pageable pageable,
            Set<String> camposPermitidos) {

        pageable.getSort().forEach(ordem -> {
            if (!camposPermitidos.contains(ordem.getProperty())) {
                throw new IllegalArgumentException(
                        "Campo de ordenação inválido: " + ordem.getProperty()
                );
            }
        });
    }
}
