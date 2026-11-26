package com.curso.hefishing.api.controller;

import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Produto;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GrupoProdutoControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private GrupoProdutoRepository grupoProdutoRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .build();
    }

    @Test
    void deveAlterarGrupo() throws Exception {

        GrupoProduto grupo = grupoProdutoRepository.save(
            new GrupoProduto("Varas")
        );

        mockMvc.perform(put("/api/grupos-produtos/{id}", grupo.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Varas e Molinetes\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(grupo.getId()))
            .andExpect(jsonPath("$.nome").value("Varas e Molinetes"));
    }

    @Test
    void deveRetornar404AoAlterarGrupoInexistente() throws Exception {

        mockMvc.perform(put("/api/grupos-produtos/999999")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Varas\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void deveRetornar409AoAlterarNomeParaNomeExistente() throws Exception {

        grupoProdutoRepository.save(new GrupoProduto("Iscas"));
        GrupoProduto grupo = grupoProdutoRepository.save(
            new GrupoProduto("Varas")
        );

        mockMvc.perform(put("/api/grupos-produtos/{id}", grupo.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"ISCAS\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void deveRetornar400QuandoNomeEmBranco() throws Exception {

        GrupoProduto grupo = grupoProdutoRepository.save(
            new GrupoProduto("Varas")
        );

        mockMvc.perform(put("/api/grupos-produtos/{id}", grupo.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\" \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.nome").exists());
    }

    @Test
    void deveInativarGrupo() throws Exception {

        GrupoProduto grupo = grupoProdutoRepository.save(
            new GrupoProduto("Varas")
        );

        mockMvc.perform(put("/api/grupos-produtos/{id}/status", grupo.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"INATIVO\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INATIVO"));
    }

    @Test
    void devePesquisarGruposComPaginacao() throws Exception {

        grupoProdutoRepository.save(new GrupoProduto("Anzóis Grandes"));
        grupoProdutoRepository.save(new GrupoProduto("Anzóis Pequenos"));
        grupoProdutoRepository.save(new GrupoProduto("Chumbadas"));

        mockMvc.perform(get("/api/grupos-produtos")
                .param("nome", "anzóis")
                .param("status", "ATIVO")
                .param("page", "0")
                .param("size", "1")
                .param("sort", "nome,desc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo.length()").value(1))
            .andExpect(jsonPath("$.conteudo[0].nome").value("Anzóis Pequenos"))
            .andExpect(jsonPath("$.totalElementos").value(2))
            .andExpect(jsonPath("$.totalPaginas").value(2))
            .andExpect(jsonPath("$.primeira").value(true))
            .andExpect(jsonPath("$.ultima").value(false));
    }

    @Test
    void deveRetornar400QuandoOrdenacaoInvalida() throws Exception {

        mockMvc.perform(get("/api/grupos-produtos")
                .param("sort", "produtos"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deveExcluirGrupoSemProdutos() throws Exception {

        GrupoProduto grupo = grupoProdutoRepository.save(
            new GrupoProduto("Boias")
        );

        mockMvc.perform(delete("/api/grupos-produtos/{id}", grupo.getId()))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        mockMvc.perform(get("/api/grupos-produtos/{id}", grupo.getId()))
            .andExpect(status().isNotFound());
    }

    @Test
    void deveRetornar409AoExcluirGrupoComProdutos() throws Exception {

        GrupoProduto grupo = grupoProdutoRepository.save(
            new GrupoProduto("Iscas")
        );
        Produto produto = new Produto(
            "7891000000001",
            "Isca de silicone",
            new BigDecimal("10.000"),
            new BigDecimal("12.90"),
            LocalDate.now()
        );
        grupo.adicionarProduto(produto);
        produtoRepository.save(produto);

        mockMvc.perform(delete("/api/grupos-produtos/{id}", grupo.getId()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value(
                "Grupo de produto não pode ser excluído porque possui produtos"));
    }

    @Test
    void deveRetornar404AoExcluirGrupoInexistente() throws Exception {

        mockMvc.perform(delete("/api/grupos-produtos/999999"))
            .andExpect(status().isNotFound());
    }
}
