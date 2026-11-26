package com.curso.hefishing.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class OpenApiDocumentationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .build();
    }

    @Test
    void devePublicarContratoOpenApiComRotasEssenciais() throws Exception {

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi", startsWith("3.")))
                .andExpect(jsonPath("$.info.title").value("HeFishing API"))
                .andExpect(jsonPath("$.info.version").value("1.0.0"))
                .andExpect(jsonPath("$.paths['/api/grupos-produtos/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/grupos-produtos/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/grupos-produtos/{id}'].delete.responses['409'].content").exists())
                .andExpect(jsonPath("$.paths['/api/fornecedores'].post").exists())
                .andExpect(jsonPath("$.paths['/api/produtos/{id}'].get.summary")
                        .value("Consultar produto por ID"))
                .andExpect(jsonPath("$.paths['/api/produtos/{id}'].get.responses['404'].content").exists())
                .andExpect(jsonPath("$.paths['/api/produtos/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/produtos/{id}/estoque/entradas'].post").exists())
                .andExpect(jsonPath("$.paths['/api/produtos/{id}/estoque/saidas'].post").exists())
                .andExpect(jsonPath("$.paths['/api/pessoas'].post").exists())
                .andExpect(jsonPath("$.paths['/api/clientes/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/colaboradores'].post").exists())
                .andExpect(jsonPath("$.paths['/api/vendas/{id}/itens'].post").exists())
                .andExpect(jsonPath("$.paths['/api/vendas/{vendaId}/itens/{itemId}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/vendas/{id}/finalizacao'].post").exists())
                .andExpect(jsonPath("$.paths['/api/vendas/{id}/cancelamento'].post").exists())
                .andExpect(jsonPath("$.paths['/api/autenticacao/refresh'].post").exists())
                .andExpect(jsonPath("$.paths['/api/autenticacao/logout'].post").exists())
                .andExpect(jsonPath("$.paths['/api/autenticacao/logout-todos'].post").exists())
                .andExpect(jsonPath("$.paths['/api/auditoria-seguranca'].get.parameters[*].name")
                        .value(hasItems("tipo", "page", "size", "sort")))
                .andExpect(jsonPath("$.paths['/api/contas-acesso/me'].get").exists())
                .andExpect(jsonPath("$.paths['/api/contas-acesso/me/senha'].put").exists())
                .andExpect(jsonPath("$.paths['/api/contas-acesso/{id}/perfis'].put").exists())
                .andExpect(jsonPath("$.paths['/api/contas-acesso/{id}/status'].put").exists())
                .andExpect(jsonPath("$.components.schemas.VendaResponse").exists())
                .andExpect(jsonPath("$.components.schemas.ProdutoResponse").exists())
                .andExpect(jsonPath("$.components.schemas.ApiError").exists());
    }

    @Test
    void devePublicarParametrosDePesquisaEPaginacao() throws Exception {

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/produtos'].get.parameters[*].name",
                        hasItems("descricao", "status", "grupoId", "fornecedorId",
                                "abaixoEstoqueMinimo", "page", "size", "sort")));
    }

    @Test
    void devePublicarParametrosDePesquisaDeVendas() throws Exception {

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/vendas'].get.parameters[*].name",
                        hasItems("status", "clienteId", "vendedorId",
                                "dataInicial", "dataFinal", "page", "size", "sort")));
    }

    @Test
    void devePublicarEsquemaDeSegurancaBearerJwt() throws Exception {

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/autenticacao/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/autenticacao/refresh'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/autenticacao/logout'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/autenticacao/logout-todos'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/health'].get.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/contas-acesso'].post.security").doesNotExist());
    }

    @Test
    void devePublicarInterfaceSwaggerUi() throws Exception {

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
