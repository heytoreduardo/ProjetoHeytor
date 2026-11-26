package com.curso.hefishing.service;

import com.curso.hefishing.domain.Fornecedor;
import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.repository.FornecedorRepository;
import com.curso.hefishing.repository.GrupoProdutoRepository;
import com.curso.hefishing.repository.ProdutoRepository;
import com.curso.hefishing.repository.VendaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;

@Service
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final GrupoProdutoRepository grupoProdutoRepository;
    private final FornecedorRepository fornecedorRepository;
    private final VendaRepository vendaRepository;
    private final EntityManager entityManager;

    public ProdutoService(
            ProdutoRepository produtoRepository,
            GrupoProdutoRepository grupoProdutoRepository,
            FornecedorRepository fornecedorRepository,
            VendaRepository vendaRepository,
            EntityManager entityManager) {
        this.produtoRepository = produtoRepository;
        this.grupoProdutoRepository = grupoProdutoRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.vendaRepository = vendaRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public Produto cadastrar(
            Produto produto,
            Long grupoId,
            Long fornecedorId) {

        if (produtoRepository.existsByCodigoBarras(
                produto.getCodigoBarras())) {

            throw new RecursoDuplicadoException(
                    "Já existe um produto com o código de barras: "
                            + produto.getCodigoBarras()
            );
        }

        GrupoProduto grupo = grupoProdutoRepository.findById(grupoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                    "Grupo de produto não encontrado: " + grupoId
                ));

        grupo.adicionarProduto(produto);

        if (fornecedorId != null) {
            Fornecedor fornecedor = fornecedorRepository
                    .findById(fornecedorId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Fornecedor não encontrado: " + fornecedorId
                    ));

            produto.associarFornecedor(fornecedor);
        }

        return produtoRepository.save(produto);
    }

    @Transactional(readOnly = true)
    public Produto buscarPorId(Long id) {
        return produtoRepository.findByIdComRelacionamentos(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                    "Produto não encontrado: " + id
                ));
    }

    @Transactional
    public Produto alterar(
            Long id,
            String descricao,
            BigDecimal valorUnitario,
            BigDecimal estoqueMinimo,
            Long grupoId,
            Long fornecedorId) {

        Produto produto = buscarPorId(id);

        GrupoProduto grupo = grupoProdutoRepository.findById(grupoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                    "Grupo de produto não encontrado: " + grupoId
                ));

        Fornecedor fornecedor = null;

        if (fornecedorId != null) {
            fornecedor = fornecedorRepository
                    .findById(fornecedorId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Fornecedor não encontrado: " + fornecedorId
                    ));
        }

        produto.alterarDescricao(descricao);
        produto.alterarValorUnitario(valorUnitario);
        produto.alterarEstoqueMinimo(estoqueMinimo);
        produto.alterarGrupo(grupo);
        produto.associarFornecedor(fornecedor);

        return produto;
    }

    @Transactional
    public Produto alterarStatus(Long id, Status status) {
        Produto produto = buscarPorId(id);

        if (status == Status.ATIVO) {
            produto.ativar();
        } else {
            produto.inativar();
        }

        return produto;
    }

    @Transactional
    public Produto receberEstoque(Long id, BigDecimal quantidade) {
        Produto produto = buscarPorId(id);
        entityManager.refresh(produto, LockModeType.PESSIMISTIC_WRITE);
        produto.receberEstoque(quantidade);

        return produto;
    }

    @Transactional
    public Produto retirarEstoque(Long id, BigDecimal quantidade) {
        Produto produto = buscarPorId(id);
        entityManager.refresh(produto, LockModeType.PESSIMISTIC_WRITE);
        produto.retirarEstoque(quantidade);

        return produto;
    }

    @Transactional
    public void excluir(Long id) {
        Produto produto = buscarPorId(id);

        if (vendaRepository.existsByItensProdutoId(id)) {
            throw new RecursoEmUsoException(
                    "Produto não pode ser excluído porque possui vendas"
            );
        }

        produtoRepository.delete(produto);
    }

    @Transactional(readOnly = true)
    public Page<Produto> pesquisar(
            String descricao,
            Status status,
            Long grupoId,
            Long fornecedorId,
            Boolean abaixoEstoqueMinimo,
            Pageable pageable) {

        validarOrdenacao(pageable, Set.of(
                "id", "codigoBarras", "descricao", "saldoEstoque",
                "valorUnitario", "estoqueMinimo", "dataCadastro", "status"
        ));

        Specification<Produto> filtros =
                (root, query, cb) -> cb.conjunction();

        if (descricao != null && !descricao.isBlank()) {
            String trecho = "%" + descricao.trim().toLowerCase(Locale.ROOT) + "%";
            filtros = filtros.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("descricao")), trecho));
        }

        if (status != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("status"), status));
        }

        if (grupoId != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("grupo").get("id"), grupoId));
        }

        if (fornecedorId != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("fornecedor").get("id"), fornecedorId));
        }

        if (Boolean.TRUE.equals(abaixoEstoqueMinimo)) {
            filtros = filtros.and((root, query, cb) ->
                    cb.lessThan(
                            root.get("saldoEstoque"),
                            root.get("estoqueMinimo")));
        }

        return produtoRepository.findAll(filtros, pageable);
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
