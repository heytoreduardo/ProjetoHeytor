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
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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
    private Long outraVendaId;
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
        if (outraVendaId != null) {
            vendaRepository.deleteById(outraVendaId);
        }
        produtoRepository.deleteById(molineteId);
        if (iscaId != null) {
            produtoRepository.deleteById(iscaId);
        }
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

    @Test
    void deveImpedirVendaAcimaDoSaldoEmFinalizacoesConcorrentes()
            throws Exception {
        Pessoa pessoaCliente = pessoaService.cadastrar(
                new Pessoa(
                        "Cliente Concorrente",
                        "cliente.concorrente@example.com",
                        "12345678909",
                        LocalDate.now()
                )
        );
        pessoaClienteId = pessoaCliente.getId();

        Pessoa pessoaVendedor = pessoaService.cadastrar(
                new Pessoa(
                        "Vendedor Concorrente",
                        "vendedor.concorrente@example.com",
                        "39053344705",
                        LocalDate.now()
                )
        );
        pessoaVendedorId = pessoaVendedor.getId();

        clienteId = clienteService.cadastrar(pessoaClienteId, null).getId();

        vendedorId = colaboradorService.cadastrar(
                pessoaVendedorId,
                "CON-001",
                FuncaoColaborador.VENDEDOR,
                LocalDate.now()
        ).getId();

        grupoId = grupoProdutoService.cadastrar(
                new GrupoProduto("Grupo Concorrencia")
        ).getId();

        molineteId = produtoService.cadastrar(
                new Produto(
                        "7890000009011",
                        "Molinete Concorrencia",
                        new BigDecimal("5.000"),
                        new BigDecimal("259.90"),
                        LocalDate.now()
                ),
                grupoId,
                null
        ).getId();

        vendaId = vendaService.cadastrar(clienteId, vendedorId).getId();
        vendaService.adicionarItem(vendaId, molineteId, new BigDecimal("4.000"));

        outraVendaId = vendaService.cadastrar(clienteId, vendedorId).getId();
        vendaService.adicionarItem(
                outraVendaId,
                molineteId,
                new BigDecimal("4.000")
        );

        CountDownLatch inicioSimultaneo = new CountDownLatch(1);
        List<ResultadoFinalizacao> resultados;

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<ResultadoFinalizacao> primeiro = executor.submit(
                    () -> finalizarAposSinal(vendaId, inicioSimultaneo));
            Future<ResultadoFinalizacao> segundo = executor.submit(
                    () -> finalizarAposSinal(outraVendaId, inicioSimultaneo));

            inicioSimultaneo.countDown();

            resultados = List.of(
                    primeiro.get(10, TimeUnit.SECONDS),
                    segundo.get(10, TimeUnit.SECONDS)
            );
        }

        assertEquals(
                1,
                resultados.stream().filter(ResultadoFinalizacao::sucesso).count()
        );
        assertTrue(
                resultados.stream()
                        .filter(resultado -> !resultado.sucesso())
                        .allMatch(resultado ->
                                "Saldo de estoque insuficiente"
                                        .equals(resultado.mensagem()))
        );

        assertEquals(
                new BigDecimal("1.000"),
                produtoRepository.findById(molineteId).orElseThrow().getSaldoEstoque()
        );

        List<StatusVenda> estados = List.of(
                vendaRepository.findById(vendaId).orElseThrow().getStatus(),
                vendaRepository.findById(outraVendaId).orElseThrow().getStatus()
        );

        assertEquals(
                1,
                estados.stream().filter(StatusVenda.FINALIZADA::equals).count()
        );
        assertEquals(
                1,
                estados.stream().filter(StatusVenda.ABERTA::equals).count()
        );
    }

    private ResultadoFinalizacao finalizarAposSinal(
            Long id,
            CountDownLatch inicioSimultaneo) throws InterruptedException {
        inicioSimultaneo.await();

        try {
            vendaService.finalizar(id);
            return new ResultadoFinalizacao(true, null);
        } catch (IllegalArgumentException e) {
            return new ResultadoFinalizacao(false, e.getMessage());
        }
    }

    private record ResultadoFinalizacao(boolean sucesso, String mensagem) {
    }
}
