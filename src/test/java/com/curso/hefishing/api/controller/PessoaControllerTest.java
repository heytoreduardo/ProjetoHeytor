package com.curso.hefishing.api.controller;

import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.repository.PessoaRepository;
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

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PessoaControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PessoaRepository pessoaRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .build();
    }

    private Pessoa criarPessoa(String nome, String email, String cpf) {
        return pessoaRepository.save(
            new Pessoa(nome, email, cpf, LocalDate.now())
        );
    }

    @Test
    void deveCadastrarPessoa() throws Exception {

        String json = """
                {
                    "nome": "Carlos Almeida",
                    "email": "Carlos@Example.com",
                    "cpf": "52998224725"
                }
                """;

        mockMvc.perform(post("/api/pessoas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.nome").value("Carlos Almeida"))
            .andExpect(jsonPath("$.email").value("carlos@example.com"))
            .andExpect(jsonPath("$.cpf").value("52998224725"))
            .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    @Test
    void deveRetornar400QuandoCpfInvalido() throws Exception {

        String json = """
                {
                    "nome": "Carlos Almeida",
                    "email": "carlos@example.com",
                    "cpf": "52998224724"
                }
                """;

        mockMvc.perform(post("/api/pessoas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.cpf").value("CPF inválido"));
    }

    @Test
    void deveRetornar400QuandoCpfComPontuacao() throws Exception {

        String json = """
                {
                    "nome": "Carlos Almeida",
                    "email": "carlos@example.com",
                    "cpf": "529.982.247-25"
                }
                """;

        mockMvc.perform(post("/api/pessoas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.cpf").exists());
    }

    @Test
    void deveRetornar409QuandoCpfJaCadastrado() throws Exception {

        criarPessoa("Carlos Almeida", "carlos@example.com", "52998224725");

        String json = """
                {
                    "nome": "Outro Carlos",
                    "email": "outro@example.com",
                    "cpf": "52998224725"
                }
                """;

        mockMvc.perform(post("/api/pessoas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("CPF já cadastrado"));
    }

    @Test
    void deveBuscarPessoaPorId() throws Exception {

        Pessoa pessoa = criarPessoa(
            "Carlos Almeida",
            "carlos@example.com",
            "52998224725"
        );

        mockMvc.perform(get("/api/pessoas/{id}", pessoa.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(pessoa.getId()))
            .andExpect(jsonPath("$.nome").value("Carlos Almeida"));
    }

    @Test
    void deveRetornar404QuandoPessoaNaoExiste() throws Exception {

        mockMvc.perform(get("/api/pessoas/999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void devePesquisarPessoasComPaginacao() throws Exception {

        criarPessoa("Carlos Almeida", "carlos@example.com", "52998224725");
        criarPessoa("Carla Souza", "carla@example.com", "11144477735");
        criarPessoa("Bruno Lima", "bruno@example.com", "39053344705");

        mockMvc.perform(get("/api/pessoas")
                .param("nome", "carl")
                .param("page", "0")
                .param("size", "1")
                .param("sort", "nome,asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo.length()").value(1))
            .andExpect(jsonPath("$.conteudo[0].nome").value("Carla Souza"))
            .andExpect(jsonPath("$.totalElementos").value(2))
            .andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void deveAlterarPessoa() throws Exception {

        Pessoa pessoa = criarPessoa(
            "Carlos Almeida",
            "carlos@example.com",
            "52998224725"
        );

        String json = """
                {
                    "nome": "Carlos Eduardo Almeida",
                    "email": "carlos.eduardo@example.com",
                    "cpf": "52998224725"
                }
                """;

        mockMvc.perform(put("/api/pessoas/{id}", pessoa.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Carlos Eduardo Almeida"))
            .andExpect(jsonPath("$.email").value("carlos.eduardo@example.com"));
    }

    @Test
    void deveInativarPessoa() throws Exception {

        Pessoa pessoa = criarPessoa(
            "Carlos Almeida",
            "carlos@example.com",
            "52998224725"
        );

        mockMvc.perform(put("/api/pessoas/{id}/status", pessoa.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"INATIVO\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INATIVO"));
    }
}
