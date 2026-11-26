package com.curso.hefishing.api.controller;

import com.curso.hefishing.domain.Fornecedor;
import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.repository.FornecedorRepository;
import com.curso.hefishing.repository.GrupoProdutoRepository;
import com.curso.hefishing.repository.ProdutoRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProdutoControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private GrupoProdutoRepository grupoProdutoRepository;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    private MockMvc mockMvc;

    private GrupoProduto grupo;
    private Fornecedor fornecedor;

    private Produto criarProduto(String codigoBarras, String descricao, String saldo) {
        Produto produto = new Produto(
            codigoBarras,
            descricao,
            new BigDecimal(saldo),
            new BigDecimal("49.90"),
            new BigDecimal("3.000"),
            LocalDate.now()
        );
        grupo.adicionarProduto(produto);

        return produtoRepository.save(produto);
    }

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .build();

        grupo = new GrupoProduto("Grupo Teste");
        grupo = grupoProdutoRepository.save(grupo);

        fornecedor = new Fornecedor(
            "Fornecedor Teste",
            "11222333000181"
        );
        fornecedor = fornecedorRepository.save(fornecedor);
    }

    @Test
    void deveCadastrarProduto() throws Exception {

        String json = """
                {
                    "codigoBarras": "7899999999999",
                    "descricao": "Isca Artificial Teste",
                    "saldoEstoque": 10.000,
                    "valorUnitario": 29.90,
                    "estoqueMinimo": 2.000,
                    "grupoId": %d,
                    "fornecedorId": %d
                }
                """.formatted(grupo.getId(), fornecedor.getId());

        mockMvc.perform(post("/api/produtos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.codigoBarras")
                .value("7899999999999"))
            .andExpect(jsonPath("$.descricao")
                .value("Isca Artificial Teste"))
            .andExpect(jsonPath("$.saldoEstoque")
                .value(10.000))
            .andExpect(jsonPath("$.valorUnitario")
                .value(29.90))
            .andExpect(jsonPath("$.estoqueMinimo")
                .value(2.000))
            .andExpect(jsonPath("$.grupoId")
                .value(grupo.getId()))
            .andExpect(jsonPath("$.fornecedorId")
                .value(fornecedor.getId()));
    }

    @Test
    void deveBuscarProdutoPorId() throws Exception {

        String json = """
                {
                    "codigoBarras": "7898888888888",
                    "descricao": "Molinete Teste",
                    "saldoEstoque": 5.000,
                    "valorUnitario": 199.90,
                    "estoqueMinimo": 1.000,
                    "grupoId": %d,
                    "fornecedorId": %d
                }
                """.formatted(grupo.getId(), fornecedor.getId());

        String location = mockMvc.perform(post("/api/produtos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getHeader("Location");

        Long id = Long.valueOf(
            location.substring(location.lastIndexOf("/") + 1)
        );

        mockMvc.perform(get("/api/produtos/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.descricao")
                .value("Molinete Teste"))
            .andExpect(jsonPath("$.codigoBarras")
                .value("7898888888888"));
    }

    @Test
    void deveRetornar404QuandoProdutoNaoExiste() throws Exception {

        mockMvc.perform(get("/api/produtos/999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void deveRetornar400QuandoDadosInvalidos() throws Exception {

        String json = """
                {
                    "codigoBarras": "",
                    "descricao": "",
                    "saldoEstoque": -10,
                    "valorUnitario": -5,
                    "estoqueMinimo": -1,
                    "grupoId": 0
                }
                """;

        mockMvc.perform(post("/api/produtos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fields").isMap());
    }

    @Test
    void devePesquisarProdutosComPaginacao() throws Exception {

        criarProduto("7890000000001", "Vara de Carbono", "10.000");
        criarProduto("7890000000002", "Vara de Fibra", "10.000");
        criarProduto("7890000000003", "Molinete Teste", "10.000");

        mockMvc.perform(get("/api/produtos")
                .param("descricao", "vara")
                .param("grupoId", grupo.getId().toString())
                .param("page", "0")
                .param("size", "1")
                .param("sort", "descricao,asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo.length()").value(1))
            .andExpect(jsonPath("$.conteudo[0].descricao")
                .value("Vara de Carbono"))
            .andExpect(jsonPath("$.pagina").value(0))
            .andExpect(jsonPath("$.tamanho").value(1))
            .andExpect(jsonPath("$.totalElementos").value(2))
            .andExpect(jsonPath("$.totalPaginas").value(2))
            .andExpect(jsonPath("$.primeira").value(true))
            .andExpect(jsonPath("$.ultima").value(false));
    }

    @Test
    void deveFiltrarProdutosAbaixoDoEstoqueMinimo() throws Exception {

        criarProduto("7890000000004", "Linha Teste", "1.000");
        criarProduto("7890000000005", "Anzol Teste", "10.000");

        mockMvc.perform(get("/api/produtos")
                .param("grupoId", grupo.getId().toString())
                .param("abaixoEstoqueMinimo", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo.length()").value(1))
            .andExpect(jsonPath("$.conteudo[0].descricao")
                .value("Linha Teste"));
    }

    @Test
    void deveRetornar400QuandoOrdenacaoInvalida() throws Exception {

        mockMvc.perform(get("/api/produtos")
                .param("sort", "grupo.nome,asc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void deveAlterarProduto() throws Exception {

        Produto produto = criarProduto("7890000000006", "Vara Antiga", "10.000");

        String json = """
                {
                    "descricao": "Vara Nova",
                    "valorUnitario": 59.90,
                    "estoqueMinimo": 4.000,
                    "grupoId": %d,
                    "fornecedorId": null
                }
                """.formatted(grupo.getId());

        mockMvc.perform(put("/api/produtos/{id}", produto.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.descricao").value("Vara Nova"))
            .andExpect(jsonPath("$.valorUnitario").value(59.90))
            .andExpect(jsonPath("$.estoqueMinimo").value(4.000))
            .andExpect(jsonPath("$.saldoEstoque").value(10.000))
            .andExpect(jsonPath("$.codigoBarras").value("7890000000006"));
    }

    @Test
    void deveRetornar404AoAlterarProdutoInexistente() throws Exception {

        String json = """
                {
                    "descricao": "Vara Nova",
                    "valorUnitario": 59.90,
                    "estoqueMinimo": 4.000,
                    "grupoId": %d
                }
                """.formatted(grupo.getId());

        mockMvc.perform(put("/api/produtos/999999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isNotFound());
    }

    @Test
    void deveInativarProduto() throws Exception {

        Produto produto = criarProduto("7890000000007", "Vara Teste", "10.000");

        mockMvc.perform(put("/api/produtos/{id}/status", produto.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"INATIVO\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INATIVO"));
    }

    @Test
    void deveRetornar400QuandoStatusInvalido() throws Exception {

        Produto produto = criarProduto("7890000000008", "Vara Teste", "10.000");

        mockMvc.perform(put("/api/produtos/{id}/status", produto.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SUSPENSO\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deveRegistrarEntradaDeEstoque() throws Exception {

        Produto produto = criarProduto("7890000000009", "Isca Teste", "10.000");

        mockMvc.perform(post("/api/produtos/{id}/estoque/entradas", produto.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantidade\":5.000}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.saldoEstoque").value(15.000));
    }

    @Test
    void deveRetornar400ESemAlterarSaldoQuandoSaidaMaiorQueSaldo() throws Exception {

        Produto produto = criarProduto("7890000000010", "Isca Teste", "10.000");

        mockMvc.perform(post("/api/produtos/{id}/estoque/saidas", produto.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantidade\":10.001}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message")
                .value("Saldo de estoque insuficiente"));

        Produto recarregado = produtoRepository.findById(produto.getId())
            .orElseThrow();

        assertEquals(new BigDecimal("10.000"), recarregado.getSaldoEstoque());
    }

    @Test
    void deveRetornar400QuandoQuantidadeInvalida() throws Exception {

        Produto produto = criarProduto("7890000000011", "Isca Teste", "10.000");

        mockMvc.perform(post("/api/produtos/{id}/estoque/saidas", produto.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantidade\":0}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.quantidade").exists());
    }

    @Test
    void deveExcluirProduto() throws Exception {

        Produto produto = criarProduto("7890000000012", "Isca Teste", "10.000");

        mockMvc.perform(delete("/api/produtos/{id}", produto.getId()))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        mockMvc.perform(get("/api/produtos/{id}", produto.getId()))
            .andExpect(status().isNotFound());
    }

    @Test
    void deveRetornar404AoExcluirProdutoInexistente() throws Exception {

        mockMvc.perform(delete("/api/produtos/999999"))
            .andExpect(status().isNotFound());
    }
}
