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
class PapeisControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PessoaRepository pessoaRepository;

    private MockMvc mockMvc;

    private Pessoa pessoa;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .build();

        pessoa = pessoaRepository.save(
            new Pessoa(
                "Carlos Almeida",
                "carlos@example.com",
                "52998224725",
                LocalDate.now()
            )
        );
    }

    @Test
    void deveCadastrarClienteEColaboradorParaAMesmaPessoa() throws Exception {

        mockMvc.perform(post("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pessoaId": %d,
                            "telefone": "(51) 99999-0000"
                        }
                        """.formatted(pessoa.getId())))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.pessoaId").value(pessoa.getId()))
            .andExpect(jsonPath("$.nome").value("Carlos Almeida"))
            .andExpect(jsonPath("$.telefone").value("(51) 99999-0000"));

        mockMvc.perform(post("/api/colaboradores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pessoaId": %d,
                            "matricula": "VEN-001",
                            "funcao": "VENDEDOR",
                            "dataAdmissao": "2026-11-01"
                        }
                        """.formatted(pessoa.getId())))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.pessoaId").value(pessoa.getId()))
            .andExpect(jsonPath("$.matricula").value("VEN-001"))
            .andExpect(jsonPath("$.funcao").value("VENDEDOR"));
    }

    @Test
    void deveRetornar409AoRepetirPapelDeCliente() throws Exception {

        String json = """
                {
                    "pessoaId": %d
                }
                """.formatted(pessoa.getId());

        mockMvc.perform(post("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isConflict());
    }

    @Test
    void deveRetornar404QuandoPessoaDoClienteNaoExiste() throws Exception {

        mockMvc.perform(post("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pessoaId\":999999}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void deveRetornar400QuandoFuncaoInvalida() throws Exception {

        mockMvc.perform(post("/api/colaboradores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pessoaId": %d,
                            "matricula": "VEN-001",
                            "funcao": "DIRETOR",
                            "dataAdmissao": "2026-11-01"
                        }
                        """.formatted(pessoa.getId())))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deveAlterarTelefoneDoCliente() throws Exception {

        String location = mockMvc.perform(post("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pessoaId\":" + pessoa.getId() + "}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getHeader("Location");

        mockMvc.perform(put(location)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"telefone\":\"(51) 98888-1111\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.telefone").value("(51) 98888-1111"));

        mockMvc.perform(get(location))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.telefone").value("(51) 98888-1111"));
    }

    @Test
    void deveAlterarMatriculaEFuncaoDoColaborador() throws Exception {

        String location = mockMvc.perform(post("/api/colaboradores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pessoaId": %d,
                            "matricula": "VEN-001",
                            "funcao": "VENDEDOR",
                            "dataAdmissao": "2026-11-01"
                        }
                        """.formatted(pessoa.getId())))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getHeader("Location");

        mockMvc.perform(put(location)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"matricula\":\"GER-001\",\"funcao\":\"GERENTE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.matricula").value("GER-001"))
            .andExpect(jsonPath("$.funcao").value("GERENTE"))
            .andExpect(jsonPath("$.dataAdmissao").value("2026-11-01"));
    }

    @Test
    void devePesquisarColaboradoresPorFuncao() throws Exception {

        mockMvc.perform(post("/api/colaboradores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pessoaId": %d,
                            "matricula": "EST-001",
                            "funcao": "ESTOQUISTA",
                            "dataAdmissao": "2026-11-01"
                        }
                        """.formatted(pessoa.getId())))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/colaboradores")
                .param("funcao", "ESTOQUISTA")
                .param("nome", "carlos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo.length()").value(1))
            .andExpect(jsonPath("$.conteudo[0].matricula").value("EST-001"));

        mockMvc.perform(get("/api/colaboradores")
                .param("funcao", "GERENTE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo.length()").value(0));
    }
}
