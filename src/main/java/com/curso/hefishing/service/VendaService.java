package com.curso.hefishing.service;

import com.curso.hefishing.domain.Cliente;
import com.curso.hefishing.domain.Colaborador;
import com.curso.hefishing.domain.ItemVenda;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.domain.StatusVenda;
import com.curso.hefishing.domain.Venda;
import com.curso.hefishing.repository.ClienteRepository;
import com.curso.hefishing.repository.ColaboradorRepository;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class VendaService {

    private final VendaRepository vendaRepository;
    private final ClienteRepository clienteRepository;
    private final ColaboradorRepository colaboradorRepository;
    private final ProdutoRepository produtoRepository;
    private final EntityManager entityManager;

    public VendaService(
            VendaRepository vendaRepository,
            ClienteRepository clienteRepository,
            ColaboradorRepository colaboradorRepository,
            ProdutoRepository produtoRepository,
            EntityManager entityManager) {
        this.vendaRepository = vendaRepository;
        this.clienteRepository = clienteRepository;
        this.colaboradorRepository = colaboradorRepository;
        this.produtoRepository = produtoRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public Venda cadastrar(Long clienteId, Long vendedorId) {
        Cliente cliente = clienteRepository.findOneById(clienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Cliente não encontrado: " + clienteId
                ));

        Colaborador vendedor = colaboradorRepository.findOneById(vendedorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Colaborador não encontrado: " + vendedorId
                ));

        validarParticipantes(cliente, vendedor);

        return vendaRepository.save(
                new Venda(cliente, vendedor, LocalDateTime.now())
        );
    }

    @Transactional(readOnly = true)
    public Venda buscarPorId(Long id) {
        return vendaRepository.findOneById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Venda não encontrada: " + id
                ));
    }

    @Transactional
    public Venda adicionarItem(
            Long vendaId,
            Long produtoId,
            BigDecimal quantidade) {

        Venda venda = buscarPorId(vendaId);

        Produto produto = produtoRepository
                .findByIdComRelacionamentos(produtoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Produto não encontrado: " + produtoId
                ));

        if (produto.getStatus() != Status.ATIVO) {
            throw new IllegalArgumentException("Produto deve estar ativo");
        }

        venda.adicionarItem(produto, quantidade);
        vendaRepository.flush();

        return venda;
    }

    @Transactional
    public Venda removerItem(Long vendaId, Long itemId) {
        Venda venda = buscarPorId(vendaId);
        venda.removerItem(itemId);

        return venda;
    }

    @Transactional
    public Venda finalizar(Long id) {
        Venda venda = buscarPorId(id);

        validarParticipantes(venda.getCliente(), venda.getVendedor());

        venda.finalizar();

        List<ItemVenda> itensOrdenados = venda.getItens().stream()
                .sorted(Comparator.comparing(
                        item -> item.getProduto().getId()))
                .toList();

        for (ItemVenda item : itensOrdenados) {
            Produto produto = item.getProduto();

            entityManager.refresh(produto, LockModeType.PESSIMISTIC_WRITE);

            if (produto.getStatus() != Status.ATIVO) {
                throw new IllegalArgumentException(
                        "Todos os produtos da venda devem estar ativos"
                );
            }

            produto.retirarEstoque(item.getQuantidade());
        }

        return venda;
    }

    @Transactional
    public Venda cancelar(Long id) {
        Venda venda = buscarPorId(id);
        venda.cancelar();

        return venda;
    }

    @Transactional(readOnly = true)
    public Page<Venda> pesquisar(
            StatusVenda status,
            Long clienteId,
            Long vendedorId,
            LocalDate dataInicial,
            LocalDate dataFinal,
            Pageable pageable) {

        validarOrdenacao(pageable, Set.of("id", "dataVenda", "status"));

        if (dataInicial != null && dataFinal != null
                && dataInicial.isAfter(dataFinal)) {
            throw new IllegalArgumentException(
                    "Data inicial não pode ser posterior à data final"
            );
        }

        Specification<Venda> filtros =
                (root, query, cb) -> cb.conjunction();

        if (status != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("status"), status));
        }

        if (clienteId != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("cliente").get("id"), clienteId));
        }

        if (vendedorId != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("vendedor").get("id"), vendedorId));
        }

        if (dataInicial != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(
                            root.get("dataVenda"),
                            dataInicial.atStartOfDay()));
        }

        if (dataFinal != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.lessThan(
                            root.get("dataVenda"),
                            dataFinal.plusDays(1).atStartOfDay()));
        }

        return vendaRepository.findAll(filtros, pageable);
    }

    private void validarParticipantes(Cliente cliente, Colaborador vendedor) {
        if (cliente.getPessoa().getStatus() != Status.ATIVO) {
            throw new IllegalArgumentException("Cliente deve estar ativo");
        }

        if (vendedor.getPessoa().getStatus() != Status.ATIVO) {
            throw new IllegalArgumentException("Vendedor deve estar ativo");
        }

        if (!vendedor.podeVender()) {
            throw new IllegalArgumentException(
                    "Colaborador deve ser vendedor ou gerente para realizar vendas"
            );
        }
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
