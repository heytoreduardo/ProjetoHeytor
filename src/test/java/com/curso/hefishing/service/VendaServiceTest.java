package com.curso.hefishing.service;

import com.curso.hefishing.domain.Cliente;
import com.curso.hefishing.domain.Colaborador;
import com.curso.hefishing.domain.FuncaoColaborador;
import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.domain.StatusVenda;
import com.curso.hefishing.domain.Venda;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VendaServiceTest {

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

    private Cliente cliente;
    private Colaborador vendedor;
    private Produto molinete;
    private Produto isca;

    private Pessoa cadastrarPessoa(String nome, String email, String cpf) {
        return pessoaService.cadastrar(
                new Pessoa(nome, email, cpf, LocalDate.now())
        );
    }

    @BeforeEach
    void setUp() {
        cliente = clienteService.cadastrar(
                cadastrarPessoa(
                        "Carlos Almeida",
                        "carlos@example.com",
                        "52998224725"
                ).getId(),
                null
        );

        vendedor = colaboradorService.cadastrar(
                cadastrarPessoa(
                        "Bruno Lima",
                        "bruno@example.com",
                        "11144477735"
                ).getId(),
                "VEN-001",
                FuncaoColaborador.VENDEDOR,
                LocalDate.now()
        );

        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Molinetes e iscas")
        );

        molinete = produtoService.cadastrar(
                new Produto(
                        "7890000000001",
                        "Molinete 3000",
                        new BigDecimal("10.000"),
                        new BigDecimal("259.90"),
                        LocalDate.now()
                ),
                grupo.getId(),
                null
        );

        isca = produtoService.cadastrar(
                new Produto(
                        "7890000000002",
                        "Isca de superfície",
                        new BigDecimal("5.000"),
                        new BigDecimal("39.90"),
                        LocalDate.now()
                ),
                grupo.getId(),
                null
        );
    }

    @Test
    void deveAbrirVendaAberta() {
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());

        assertNotNull(venda.getId());
        assertEquals(StatusVenda.ABERTA, venda.getStatus());
    }

    @Test
    void deveImpedirVendaComVendedorSemFuncaoComercial() {
        Colaborador estoquista = colaboradorService.cadastrar(
                cadastrarPessoa(
                        "Marcos Souza",
                        "marcos@example.com",
                        "39053344705"
                ).getId(),
                "EST-001",
                FuncaoColaborador.ESTOQUISTA,
                LocalDate.now()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.cadastrar(cliente.getId(), estoquista.getId())
        );
    }

    @Test
    void deveImpedirVendaParaClienteInativo() {
        pessoaService.alterarStatus(cliente.getPessoa().getId(), Status.INATIVO);

        assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.cadastrar(cliente.getId(), vendedor.getId())
        );
    }

    @Test
    void deveAdicionarItemComPrecoAtualDoProduto() {
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());

        vendaService.adicionarItem(venda.getId(), molinete.getId(), new BigDecimal("2.000"));
        Venda atualizada = vendaService.adicionarItem(
                venda.getId(),
                isca.getId(),
                new BigDecimal("3.000")
        );

        assertEquals(2, atualizada.getItens().size());
        assertEquals(new BigDecimal("639.50"), atualizada.calcularTotal());
    }

    @Test
    void deveImpedirItemDeProdutoInativo() {
        produtoService.alterarStatus(isca.getId(), Status.INATIVO);
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());

        assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.adicionarItem(
                        venda.getId(),
                        isca.getId(),
                        new BigDecimal("1.000")
                )
        );
    }

    @Test
    void deveRemoverItem() {
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());
        Venda comItem = vendaService.adicionarItem(
                venda.getId(),
                molinete.getId(),
                new BigDecimal("1.000")
        );

        Venda semItem = vendaService.removerItem(
                venda.getId(),
                comItem.getItens().get(0).getId()
        );

        assertTrue(semItem.getItens().isEmpty());
    }

    @Test
    void deveFinalizarVendaBaixandoEstoque() {
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());
        vendaService.adicionarItem(venda.getId(), molinete.getId(), new BigDecimal("2.000"));
        vendaService.adicionarItem(venda.getId(), isca.getId(), new BigDecimal("1.000"));

        Venda finalizada = vendaService.finalizar(venda.getId());

        assertEquals(StatusVenda.FINALIZADA, finalizada.getStatus());
        assertEquals(
                new BigDecimal("8.000"),
                produtoService.buscarPorId(molinete.getId()).getSaldoEstoque()
        );
        assertEquals(
                new BigDecimal("4.000"),
                produtoService.buscarPorId(isca.getId()).getSaldoEstoque()
        );
    }

    @Test
    void deveImpedirFinalizarVendaVazia() {
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());

        assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.finalizar(venda.getId())
        );
    }

    @Test
    void deveImpedirFinalizarDuasVezes() {
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());
        vendaService.adicionarItem(venda.getId(), molinete.getId(), new BigDecimal("1.000"));
        vendaService.finalizar(venda.getId());

        assertThrows(
                IllegalStateException.class,
                () -> vendaService.finalizar(venda.getId())
        );
        assertEquals(
                new BigDecimal("9.000"),
                produtoService.buscarPorId(molinete.getId()).getSaldoEstoque()
        );
    }

    @Test
    void deveCancelarVendaSemAlterarEstoque() {
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());
        vendaService.adicionarItem(venda.getId(), molinete.getId(), new BigDecimal("2.000"));

        Venda cancelada = vendaService.cancelar(venda.getId());

        assertEquals(StatusVenda.CANCELADA, cancelada.getStatus());
        assertEquals(
                new BigDecimal("10.000"),
                produtoService.buscarPorId(molinete.getId()).getSaldoEstoque()
        );
    }

    @Test
    void deveLancarExcecaoAoBuscarVendaInexistente() {
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> vendaService.buscarPorId(999999L)
        );
    }

    @Test
    void devePesquisarPorStatusECliente() {
        Venda aberta = vendaService.cadastrar(cliente.getId(), vendedor.getId());
        Venda cancelada = vendaService.cadastrar(cliente.getId(), vendedor.getId());
        vendaService.cancelar(cancelada.getId());

        Page<Venda> pagina = vendaService.pesquisar(
                StatusVenda.ABERTA,
                cliente.getId(),
                null,
                LocalDate.now(),
                LocalDate.now(),
                PageRequest.of(0, 10, Sort.by("id"))
        );

        assertEquals(1, pagina.getTotalElements());
        assertEquals(aberta.getId(), pagina.getContent().get(0).getId());
    }

    @Test
    void deveRejeitarPeriodoInvertido() {
        assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.pesquisar(
                        null,
                        null,
                        null,
                        LocalDate.now(),
                        LocalDate.now().minusDays(1),
                        PageRequest.of(0, 10)
                )
        );
    }

    @Test
    void deveRejeitarOrdenacaoInvalida() {
        assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.pesquisar(
                        null,
                        null,
                        null,
                        null,
                        null,
                        PageRequest.of(0, 10, Sort.by("total"))
                )
        );
    }

    @Test
    void deveImpedirExcluirProdutoVendido() {
        Venda venda = vendaService.cadastrar(cliente.getId(), vendedor.getId());
        vendaService.adicionarItem(venda.getId(), molinete.getId(), new BigDecimal("1.000"));

        assertThrows(
                RecursoEmUsoException.class,
                () -> produtoService.excluir(molinete.getId())
        );
    }
}
