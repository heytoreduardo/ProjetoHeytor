package com.curso.hefishing.api;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.repository.ContaAcessoRepository;
import com.curso.hefishing.repository.PessoaRepository;
import com.curso.hefishing.service.ContaAcessoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ContaAcessoSecurityTest {

    private static final String SENHA = "isca-viva-no-rio-2026";

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private ContaAcessoRepository contaAcessoRepository;

    @Autowired
    private ContaAcessoService contaAcessoService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .apply(springSecurity())
            .build();
    }

    private Pessoa criarPessoa(String email, String cpf) {
        return pessoaRepository.save(
            new Pessoa("Heytor Eduardo", email, cpf, LocalDate.now())
        );
    }

    private ContaAcesso criarConta(String login) {
        Pessoa pessoa = criarPessoa(login + "@example.com", "52998224725");

        return contaAcessoService.cadastrar(pessoa.getId(), login, SENHA);
    }

    @Test
    void devePermitirHealthSemAutenticacao() throws Exception {

        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk());
    }

    @Test
    void deveNegarRotaProtegidaSemAutenticacao() throws Exception {

        mockMvc.perform(get("/api/produtos"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string("WWW-Authenticate", "Basic realm=\"Realm\""));
    }

    @Test
    void devePermitirCadastroDePessoaSemAutenticacao() throws Exception {

        String json = """
                {
                    "nome": "Heytor Eduardo",
                    "email": "heytor@example.com",
                    "cpf": "52998224725"
                }
                """;

        mockMvc.perform(post("/api/pessoas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated());
    }

    @Test
    void deveCadastrarContaGuardandoHashSemExporSenha() throws Exception {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");

        String json = """
                {
                    "pessoaId": %d,
                    "login": "Heytor.Eduardo",
                    "senha": "%s"
                }
                """.formatted(pessoa.getId(), SENHA);

        mockMvc.perform(post("/api/contas-acesso")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.pessoaId").value(pessoa.getId()))
            .andExpect(jsonPath("$.nomePessoa").value("Heytor Eduardo"))
            .andExpect(jsonPath("$.login").value("heytor.eduardo"))
            .andExpect(jsonPath("$.status").value("ATIVA"))
            .andExpect(jsonPath("$.perfis[0]").value("OPERADOR"))
            .andExpect(jsonPath("$.senha").doesNotExist())
            .andExpect(jsonPath("$.senhaHash").doesNotExist());

        ContaAcesso conta = contaAcessoRepository
            .findByLoginIgnoreCase("heytor.eduardo")
            .orElseThrow();

        assertNotEquals(SENHA, conta.getSenhaHash());
        assertTrue(conta.getSenhaHash().startsWith("{bcrypt}"));
        assertTrue(passwordEncoder.matches(SENHA, conta.getSenhaHash()));
    }

    @Test
    void deveRetornar400QuandoSenhaCurta() throws Exception {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");

        String json = """
                {
                    "pessoaId": %d,
                    "login": "heytor",
                    "senha": "curta"
                }
                """.formatted(pessoa.getId());

        mockMvc.perform(post("/api/contas-acesso")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.senha")
                .value("Senha deve possuir entre 12 e 72 caracteres"));
    }

    @Test
    void deveConsultarPropriaContaComBasicCorreto() throws Exception {
        criarConta("heytor");

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("heytor", SENHA)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.login").value("heytor"))
            .andExpect(jsonPath("$.perfis[0]").value("OPERADOR"))
            .andExpect(jsonPath("$.senha").doesNotExist())
            .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void deveAceitarLoginSemDiferenciarMaiusculas() throws Exception {
        criarConta("heytor");

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("HEYTOR", SENHA)))
            .andExpect(status().isOk());
    }

    @Test
    void deveRetornar401ComSenhaErradaOuLoginInexistente() throws Exception {
        criarConta("heytor");

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("heytor", "senha-errada-2026")))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("ninguem", SENHA)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRetornar401QuandoContaEstaBloqueada() throws Exception {
        ContaAcesso conta = criarConta("heytor");
        conta.bloquear();

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("heytor", SENHA)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRetornar401QuandoPessoaEstaInativa() throws Exception {
        ContaAcesso conta = criarConta("heytor");
        conta.getPessoa().inativar();

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("heytor", SENHA)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveAlterarSenhaEPassarARejeitarASenhaAnterior() throws Exception {
        criarConta("heytor");

        String json = """
                {
                    "senhaAtual": "%s",
                    "novaSenha": "molinete-leve-na-pedra-2026"
                }
                """.formatted(SENHA);

        mockMvc.perform(put("/api/contas-acesso/me/senha")
                .with(httpBasic("heytor", SENHA))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("heytor", SENHA)))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("heytor", "molinete-leve-na-pedra-2026")))
            .andExpect(status().isOk());
    }

    @Test
    void deveRetornar400QuandoSenhaAtualEstaIncorreta() throws Exception {
        criarConta("heytor");

        String json = """
                {
                    "senhaAtual": "senha-errada-2026",
                    "novaSenha": "molinete-leve-na-pedra-2026"
                }
                """;

        mockMvc.perform(put("/api/contas-acesso/me/senha")
                .with(httpBasic("heytor", SENHA))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Senha atual inválida"));
    }

    @Test
    void deveExigirAutenticacaoParaAlterarSenha() throws Exception {

        mockMvc.perform(put("/api/contas-acesso/me/senha")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "senhaAtual": "qualquer-senha-2026",
                            "novaSenha": "molinete-leve-na-pedra-2026"
                        }
                        """))
            .andExpect(status().isUnauthorized());
    }
}
