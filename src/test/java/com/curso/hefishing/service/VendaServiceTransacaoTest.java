package com.curso.hefishing.service;

import com.curso.hefishing.domain.Cliente;
import com.curso.hefishing.domain.Colaborador;
import com.curso.hefishing.domain.FuncaoColaborador;
import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.domain.StatusVenda;
import com.curso.hefishing.domain.Venda;
import com.curso.hefishing.repository.ClienteRepository;
import com.curso.hefishing.repository.ColaboradorRepository;
import com.curso.hefishing.repository.GrupoProdutoRepository;
import com.curso.hefishing.repository.PessoaRepository;
import com.curso.hefishing.repository.ProdutoRepository;
import com.curso.hefishing.repository.VendaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class VendaServiceTransacaoTest {

    @Autowired
    private VendaService vendaService;

    @Autowired
    private PessoaService pessoaService;

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private ColaboradorService colaboradorService;

    @Autowired
    private GrupoProdutoService grupoProdutoService;

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private VendaRepository vendaRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private GrupoProdutoRepository grupoProdutoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ColaboradorRepository colaboradorRepository;

    @Autowired
    private PessoaRepository pessoaRepository;

    private Long vendaId;
    private Long molineteId;
    private Long iscaId;
    private Long grupoId;
    private Long clienteId;
    private Long vendedorId;
    private Long pessoaClienteId;
    private Long pessoaVendedorId;

    @AfterEach
    void limpar() {
        if (vendaId != null) {
            vendaRepository.deleteById(vendaId);
        }
        produtoRepository.deleteById(molineteId);
        produtoRepository.deleteById(iscaId);
        grupoProdutoRepository.deleteById(grupoId);
        clienteRepository.deleteById(clienteId);
        colaboradorRepository.deleteById(vendedorId);
        pessoaRepository.deleteById(pessoaClienteId);
        pessoaRepository.deleteById(pessoaVendedorId);
    }

    @Test
    void deveManterEstoqueEVendaIntactosQuandoUmItemNaoTemSaldo() {
        Pessoa pessoaCliente = pessoaService.cadastrar(
                new Pessoa(
                        "Cliente Transacao",
                        "cliente.transacao@example.com",
                        "52998224725",
                        LocalDate.now()
                )
        );
        pessoaClienteId = pessoaCliente.getId();

        Pessoa pessoaVendedor = pessoaService.cadastrar(
                new Pessoa(
                        "Vendedor Transacao",
                        "vendedor.transacao@example.com",
                        "11144477735",
                        LocalDate.now()
                )
        );
        pessoaVendedorId = pessoaVendedor.getId();

        Cliente cliente = clienteService.cadastrar(pessoaClienteId, null);
        clienteId = cliente.getId();

        Colaborador vendedor = colaboradorService.cadastrar(
                pessoaVendedorId,
                "TRX-001",
                FuncaoColaborador.VENDEDOR,
                LocalDate.now()
        );
        vendedorId = vendedor.getId();

        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Grupo Transacao")
        );
        grupoId = grupo.getId();

        molineteId = produtoService.cadastrar(
                new Produto(
                        "7890000009001",
                        "Molinete Transacao",
                        new BigDecimal("10.000"),
                        new BigDecimal("259.90"),
                        LocalDate.now()
                ),
                grupoId,
                null
        ).getId();

        iscaId = produtoService.cadastrar(
                new Produto(
                        "7890000009002",
                        "Isca Transacao",
                        new BigDecimal("1.000"),
                        new BigDecimal("39.90"),
                        LocalDate.now()
                ),
                grupoId,
                null
        ).getId();

        vendaId = vendaService.cadastrar(clienteId, vendedorId).getId();
        vendaService.adicionarItem(vendaId, molineteId, new BigDecimal("2.000"));
        vendaService.adicionarItem(vendaId, iscaId, new BigDecimal("5.000"));

        assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.finalizar(vendaId)
        );

        assertEquals(
                new BigDecimal("10.000"),
                produtoRepository.findById(molineteId).orElseThrow().getSaldoEstoque()
        );
        assertEquals(
                new BigDecimal("1.000"),
                produtoRepository.findById(iscaId).orElseThrow().getSaldoEstoque()
        );

        Venda venda = vendaRepository.findById(vendaId).orElseThrow();

        assertEquals(StatusVenda.ABERTA, venda.getStatus());
    }
}
