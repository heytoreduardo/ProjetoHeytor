package com.curso.hefishing.api.controller;

import com.curso.hefishing.domain.Cliente;
import com.curso.hefishing.domain.Colaborador;
import com.curso.hefishing.domain.FuncaoColaborador;
import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.repository.ClienteRepository;
import com.curso.hefishing.repository.ColaboradorRepository;
import com.curso.hefishing.repository.GrupoProdutoRepository;
import com.curso.hefishing.repository.PessoaRepository;
import com.curso.hefishing.repository.ProdutoRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VendaControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ColaboradorRepository colaboradorRepository;

    @Autowired
    private GrupoProdutoRepository grupoProdutoRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    private MockMvc mockMvc;

    private Cliente cliente;
    private Colaborador vendedor;
    private GrupoProduto grupo;
    private Produto molinete;
    private Produto isca;

    private Produto criarProduto(String codigoBarras, String descricao, String saldo, String valor) {
        Produto produto = new Produto(
            codigoBarras,
            descricao,
            new BigDecimal(saldo),
            new BigDecimal(valor),
            LocalDate.now()
        );
        grupo.adicionarProduto(produto);

        return produtoRepository.save(produto);
    }

    private Long abrirVenda() throws Exception {

        String body = mockMvc.perform(post("/api/vendas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "clienteId": %d,
                            "vendedorId": %d
                        }
                        """.formatted(cliente.getId(), vendedor.getId())))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();

        return Long.valueOf(JsonPath.read(body, "$.id").toString());
    }

    private String incluirItem(Long vendaId, Produto produto, String quantidade) throws Exception {

        return mockMvc.perform(post("/api/vendas/{id}/itens", vendaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "produtoId": %d,
                            "quantidade": %s
                        }
                        """.formatted(produto.getId(), quantidade)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    }

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .build();

        Pessoa pessoaCliente = pessoaRepository.save(
            new Pessoa(
                "Carlos Almeida",
                "carlos@example.com",
                "52998224725",
                LocalDate.now()
            )
        );

        Pessoa pessoaVendedor = pessoaRepository.save(
            new Pessoa(
                "Bruno Lima",
                "bruno@example.com",
                "11144477735",
                LocalDate.now()
            )
        );

        cliente = clienteRepository.save(new Cliente(pessoaCliente, null));

        vendedor = colaboradorRepository.save(
            new Colaborador(
                pessoaVendedor,
                "VEN-001",
                FuncaoColaborador.VENDEDOR,
                LocalDate.now()
            )
        );

        grupo = grupoProdutoRepository.save(new GrupoProduto("Grupo Teste"));

        molinete = criarProduto("7890000000001", "Molinete Teste", "10.000", "259.90");
        isca = criarProduto("7890000000002", "Isca Teste", "5.000", "39.90");
    }

    @Test
    void deveAbrirVenda() throws Exception {

        mockMvc.perform(post("/api/vendas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "clienteId": %d,
                            "vendedorId": %d
                        }
                        """.formatted(cliente.getId(), vendedor.getId())))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.status").value("ABERTA"))
            .andExpect(jsonPath("$.clienteNome").value("Carlos Almeida"))
            .andExpect(jsonPath("$.vendedorNome").value("Bruno Lima"))
            .andExpect(jsonPath("$.itens.length()").value(0))
            .andExpect(jsonPath("$.total").value(0.00));
    }

    @Test
    void deveRetornar404QuandoClienteNaoExiste() throws Exception {

        mockMvc.perform(post("/api/vendas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "clienteId": 999999,
                            "vendedorId": %d
                        }
                        """.formatted(vendedor.getId())))
            .andExpect(status().isNotFound());
    }

    @Test
    void deveRetornar400QuandoVendedorNaoPodeVender() throws Exception {

        Pessoa pessoaEstoquista = pessoaRepository.save(
            new Pessoa(
                "Marcos Souza",
                "marcos@example.com",
                "39053344705",
                LocalDate.now()
            )
        );

        Colaborador estoquista = colaboradorRepository.save(
            new Colaborador(
                pessoaEstoquista,
                "EST-001",
                FuncaoColaborador.ESTOQUISTA,
                LocalDate.now()
            )
        );

        mockMvc.perform(post("/api/vendas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "clienteId": %d,
                            "vendedorId": %d
                        }
                        """.formatted(cliente.getId(), estoquista.getId())))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deveAdicionarItensEPreservarPrecoHistorico() throws Exception {

        Long vendaId = abrirVenda();

        incluirItem(vendaId, molinete, "2.000");
        incluirItem(vendaId, isca, "3.000");

        molinete.alterarValorUnitario(new BigDecimal("299.90"));
        produtoRepository.flush();

        mockMvc.perform(get("/api/vendas/{id}", vendaId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.itens.length()").value(2))
            .andExpect(jsonPath("$.itens[0].produtoDescricao").value("Molinete Teste"))
            .andExpect(jsonPath("$.itens[0].valorUnitario").value(259.90))
            .andExpect(jsonPath("$.itens[0].subtotal").value(519.80))
            .andExpect(jsonPath("$.total").value(639.50));
    }

    @Test
    void deveRetornar400QuandoProdutoRepetido() throws Exception {

        Long vendaId = abrirVenda();
        incluirItem(vendaId, molinete, "1.000");

        mockMvc.perform(post("/api/vendas/{id}/itens", vendaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "produtoId": %d,
                            "quantidade": 1.000
                        }
                        """.formatted(molinete.getId())))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Produto já incluído na venda"));
    }

    @Test
    void deveRetornar400QuandoQuantidadeInvalida() throws Exception {

        Long vendaId = abrirVenda();

        mockMvc.perform(post("/api/vendas/{id}/itens", vendaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "produtoId": %d,
                            "quantidade": 0
                        }
                        """.formatted(molinete.getId())))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.quantidade").exists());
    }

    @Test
    void deveRemoverEReincluirItem() throws Exception {

        Long vendaId = abrirVenda();
        String corpo = incluirItem(vendaId, molinete, "1.000");
        Long itemId = Long.valueOf(JsonPath.read(corpo, "$.itens[0].id").toString());

        mockMvc.perform(delete("/api/vendas/{vendaId}/itens/{itemId}", vendaId, itemId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.itens.length()").value(0));

        mockMvc.perform(post("/api/vendas/{id}/itens", vendaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "produtoId": %d,
                            "quantidade": 4.000
                        }
                        """.formatted(molinete.getId())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.itens.length()").value(1))
            .andExpect(jsonPath("$.itens[0].quantidade").value(4.000));
    }

    @Test
    void deveFinalizarVendaEBaixarEstoque() throws Exception {

        Long vendaId = abrirVenda();
        incluirItem(vendaId, molinete, "2.000");
        incluirItem(vendaId, isca, "1.000");

        mockMvc.perform(post("/api/vendas/{id}/finalizacao", vendaId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("FINALIZADA"));

        mockMvc.perform(get("/api/produtos/{id}", molinete.getId()))
            .andExpect(jsonPath("$.saldoEstoque").value(8.000));

        mockMvc.perform(get("/api/produtos/{id}", isca.getId()))
            .andExpect(jsonPath("$.saldoEstoque").value(4.000));
    }

    @Test
    void deveRetornar400AoFinalizarVendaVazia() throws Exception {

        Long vendaId = abrirVenda();

        mockMvc.perform(post("/api/vendas/{id}/finalizacao", vendaId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message")
                .value("Venda deve possuir ao menos um item"));
    }

    @Test
    void deveRetornar400ESemBaixaQuandoSaldoInsuficiente() throws Exception {

        Long vendaId = abrirVenda();
        incluirItem(vendaId, isca, "6.000");

        mockMvc.perform(post("/api/vendas/{id}/finalizacao", vendaId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Saldo de estoque insuficiente"));

        assertEquals(
            new BigDecimal("5.000"),
            produtoRepository.findById(isca.getId()).orElseThrow().getSaldoEstoque()
        );
    }

    @Test
    void deveRetornar400AoCancelarVendaFinalizada() throws Exception {

        Long vendaId = abrirVenda();
        incluirItem(vendaId, molinete, "1.000");

        mockMvc.perform(post("/api/vendas/{id}/finalizacao", vendaId))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/vendas/{id}/cancelamento", vendaId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message")
                .value("Somente vendas abertas podem ser alteradas"));
    }

    @Test
    void deveCancelarVendaAberta() throws Exception {

        Long vendaId = abrirVenda();
        incluirItem(vendaId, molinete, "1.000");

        mockMvc.perform(post("/api/vendas/{id}/cancelamento", vendaId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELADA"));

        assertEquals(
            new BigDecimal("10.000"),
            produtoRepository.findById(molinete.getId()).orElseThrow().getSaldoEstoque()
        );
    }

    @Test
    void deveRetornar404QuandoVendaNaoExiste() throws Exception {

        mockMvc.perform(get("/api/vendas/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void devePesquisarVendasComFiltrosEPaginacao() throws Exception {

        Long aberta = abrirVenda();
        Long cancelada = abrirVenda();

        mockMvc.perform(post("/api/vendas/{id}/cancelamento", cancelada))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/vendas")
                .param("status", "ABERTA")
                .param("clienteId", cliente.getId().toString())
                .param("dataInicial", LocalDate.now().toString())
                .param("dataFinal", LocalDate.now().toString())
                .param("page", "0")
                .param("size", "10")
                .param("sort", "id,desc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo.length()").value(1))
            .andExpect(jsonPath("$.conteudo[0].id").value(aberta))
            .andExpect(jsonPath("$.conteudo[0].clienteNome").value("Carlos Almeida"))
            .andExpect(jsonPath("$.conteudo[0].itens").doesNotExist());
    }

    @Test
    void deveRetornar400QuandoPeriodoInvertido() throws Exception {

        mockMvc.perform(get("/api/vendas")
                .param("dataInicial", "2026-11-30")
                .param("dataFinal", "2026-11-01"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar409AoExcluirProdutoVendido() throws Exception {

        Long vendaId = abrirVenda();
        incluirItem(vendaId, molinete, "1.000");

        mockMvc.perform(delete("/api/produtos/{id}", molinete.getId()))
            .andExpect(status().isConflict());
    }
}
