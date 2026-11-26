package com.curso.hefishing.api;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.EventoSeguranca;
import com.curso.hefishing.domain.PerfilAcesso;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.ProtecaoAutenticacao;
import com.curso.hefishing.domain.TipoEventoSeguranca;
import com.curso.hefishing.repository.ContaAcessoRepository;
import com.curso.hefishing.repository.EventoSegurancaRepository;
import com.curso.hefishing.repository.PessoaRepository;
import com.curso.hefishing.repository.ProtecaoAutenticacaoRepository;
import com.curso.hefishing.repository.SessaoRefreshTokenRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class ProtecaoAutenticacaoApiTest {

    private static final String SENHA = "isca-viva-no-rio-2026";
    private static final String SENHA_INCORRETA = "senha-incorreta-2026";

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private ContaAcessoRepository contaAcessoRepository;

    @Autowired
    private ProtecaoAutenticacaoRepository protecaoRepository;

    @Autowired
    private EventoSegurancaRepository eventoRepository;

    @Autowired
    private SessaoRefreshTokenRepository sessaoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    private ContaAcesso operador;
    private ContaAcesso administrador;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .apply(springSecurity())
            .build();

        operador = criarConta("login.protegido", "52998224725", false);
        administrador = criarConta("admin.auditoria", "11144477735", true);
    }

    @AfterEach
    void limparCenario() {
        eventoRepository.deleteAll();
        protecaoRepository.deleteAll();
        sessaoRepository.deleteAll();
        contaAcessoRepository.findAll().forEach(conta -> {
            if (conta.getLogin().equals("bruno")) {
                contaAcessoRepository.deleteById(conta.getId());
                pessoaRepository.deleteById(conta.getPessoa().getId());
            }
        });
        contaAcessoRepository.deleteById(operador.getId());
        contaAcessoRepository.deleteById(administrador.getId());
        pessoaRepository.deleteById(operador.getPessoa().getId());
        pessoaRepository.deleteById(administrador.getPessoa().getId());
    }

    private ContaAcesso criarConta(String login, String cpf, boolean administrador) {
        Pessoa pessoa = pessoaRepository.saveAndFlush(
            new Pessoa("Heytor Eduardo", login + "@example.com", cpf, LocalDate.now())
        );
        ContaAcesso conta = new ContaAcesso(pessoa, login, passwordEncoder.encode(SENHA));

        if (administrador) {
            conta.concederPerfil(PerfilAcesso.ADMINISTRADOR);
        }

        return contaAcessoRepository.saveAndFlush(conta);
    }

    private String corpoLogin(String login, String senha) {
        return """
                {
                    "login": "%s",
                    "senha": "%s"
                }
                """.formatted(login, senha);
    }

    private void loginEsperandoNaoAutorizado(String login, String senha) throws Exception {
        mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLogin(login, senha)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Login ou senha inválidos"));
    }

    private String login(String login) throws Exception {
        return mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLogin(login, SENHA)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    }

    private String bearer(String login) throws Exception {
        return "Bearer " + JsonPath.read(login(login), "$.accessToken");
    }

    private ProtecaoAutenticacao buscarProtecao() {
        return protecaoRepository.findAll().get(0);
    }

    @Test
    void deveBloquearAposCincoFalhasERecusarMesmoComASenhaCorreta() throws Exception {

        for (int tentativa = 1; tentativa <= 5; tentativa++) {
            loginEsperandoNaoAutorizado("login.protegido", SENHA_INCORRETA);
        }

        loginEsperandoNaoAutorizado("login.protegido", SENHA);

        ProtecaoAutenticacao protecao = buscarProtecao();
        assertEquals(5, protecao.getFalhasConsecutivas());
        assertNotNull(protecao.getBloqueadaAte());
        assertEquals(5, eventoRepository.countByTipo(TipoEventoSeguranca.LOGIN_FALHA));
        assertEquals(1, eventoRepository.countByTipo(
            TipoEventoSeguranca.BLOQUEIO_TEMPORARIO_ATIVADO));
        assertEquals(1, eventoRepository.countByTipo(
            TipoEventoSeguranca.LOGIN_RECUSADO_BLOQUEIO));
        assertEquals(0, eventoRepository.countByTipo(TipoEventoSeguranca.LOGIN_SUCESSO));
    }

    @Test
    void deveLimparAsFalhasQuandoOLoginForValido() throws Exception {

        for (int tentativa = 1; tentativa <= 4; tentativa++) {
            loginEsperandoNaoAutorizado("login.protegido", SENHA_INCORRETA);
        }

        login("login.protegido");

        ProtecaoAutenticacao protecao = buscarProtecao();
        assertEquals(0, protecao.getFalhasConsecutivas());
        assertNull(protecao.getBloqueadaAte());
        assertEquals(1, eventoRepository.countByTipo(TipoEventoSeguranca.LOGIN_SUCESSO));
    }

    @Test
    void deveBloquearOLoginSemDiferenciarMaiusculas() throws Exception {

        for (int tentativa = 1; tentativa <= 5; tentativa++) {
            loginEsperandoNaoAutorizado("LOGIN.Protegido", SENHA_INCORRETA);
        }

        loginEsperandoNaoAutorizado("login.protegido", SENHA);

        assertEquals(1, protecaoRepository.count());
    }

    @Test
    void deveResponderIgualParaLoginInexistente() throws Exception {

        loginEsperandoNaoAutorizado("login.inexistente", SENHA_INCORRETA);

        EventoSeguranca evento = eventoRepository.findAll().get(0);
        assertEquals(TipoEventoSeguranca.LOGIN_FALHA, evento.getTipo());
        assertNull(evento.getAlvoContaId());
        assertEquals("127.0.0.1", evento.getEnderecoOrigem());
    }

    @Test
    void naoDevePersistirLoginSenhaOuTokenNosRegistros() throws Exception {

        loginEsperandoNaoAutorizado("login.inexistente", SENHA_INCORRETA);
        login("login.protegido");

        List<String> textos = new ArrayList<>();
        eventoRepository.findAll().forEach(evento -> textos.add(String.join("|",
            String.valueOf(evento.getIdentificadorHash()),
            String.valueOf(evento.getEnderecoOrigem()))));
        protecaoRepository.findAll().forEach(protecao ->
            textos.add(protecao.getChaveLogin()));

        assertFalse(textos.isEmpty());

        for (String texto : textos) {
            assertFalse(texto.contains("login.inexistente"));
            assertFalse(texto.contains("login.protegido"));
            assertFalse(texto.contains(SENHA_INCORRETA));
            assertFalse(texto.contains(SENHA));
        }
    }

    @Test
    void deveAuditarCriacaoDeContaEAlteracoesAdministrativas() throws Exception {
        String bearer = bearer("admin.auditoria");
        Pessoa nova = pessoaRepository.saveAndFlush(
            new Pessoa("Bruno Pescador", "bruno@example.com", "39053344705", LocalDate.now())
        );

        String resposta = mockMvc.perform(post("/api/contas-acesso")
                .header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pessoaId": %d,
                            "login": "bruno",
                            "senha": "%s"
                        }
                        """.formatted(nova.getId(), SENHA)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        Number contaId = JsonPath.read(resposta, "$.id");

        mockMvc.perform(put("/api/contas-acesso/" + contaId + "/status")
                .header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"BLOQUEADA\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(put("/api/contas-acesso/" + contaId + "/perfis")
                .header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"perfis\": [\"OPERADOR\", \"ADMINISTRADOR\"]}"))
            .andExpect(status().isOk());

        assertEquals(1, eventoRepository.countByTipo(TipoEventoSeguranca.CONTA_CRIADA));
        assertEquals(1, eventoRepository.countByTipo(TipoEventoSeguranca.STATUS_ALTERADO));
        assertEquals(1, eventoRepository.countByTipo(TipoEventoSeguranca.PERFIS_ALTERADOS));
        assertTrue(eventoRepository.findAll().stream()
            .filter(evento -> evento.getTipo() != TipoEventoSeguranca.LOGIN_SUCESSO)
            .allMatch(evento -> administrador.getId().equals(evento.getAtorContaId())
                && contaId.longValue() == evento.getAlvoContaId()));
    }

    @Test
    void deveAuditarRefreshELogout() throws Exception {
        String refreshToken = JsonPath.read(login("login.protegido"), "$.refreshToken");
        String corpo = "{\"refreshToken\": \"%s\"}".formatted(refreshToken);

        String renovada = mockMvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        mockMvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\": \"token-que-nao-existe\"}"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/autenticacao/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo))
            .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/autenticacao/logout-todos")
                .header(HttpHeaders.AUTHORIZATION,
                    "Bearer " + JsonPath.read(renovada, "$.accessToken")))
            .andExpect(status().isNoContent());

        assertEquals(1, eventoRepository.countByTipo(TipoEventoSeguranca.REFRESH_SUCESSO));
        assertEquals(2, eventoRepository.countByTipo(TipoEventoSeguranca.REFRESH_FALHA));
        assertEquals(1, eventoRepository.countByTipo(TipoEventoSeguranca.LOGOUT));
        assertEquals(1, eventoRepository.countByTipo(TipoEventoSeguranca.LOGOUT_GLOBAL));
    }

    @Test
    void deveNegarConsultaDeAuditoriaParaOperadorESemToken() throws Exception {

        mockMvc.perform(get("/api/auditoria-seguranca"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auditoria-seguranca")
                .header(HttpHeaders.AUTHORIZATION, bearer("login.protegido")))
            .andExpect(status().isForbidden());
    }

    @Test
    void devePermitirConsultaPaginadaEFiltradaParaAdministrador() throws Exception {
        loginEsperandoNaoAutorizado("login.inexistente", SENHA_INCORRETA);
        loginEsperandoNaoAutorizado("login.protegido", SENHA_INCORRETA);
        String bearer = bearer("admin.auditoria");

        mockMvc.perform(get("/api/auditoria-seguranca")
                .param("tipo", "LOGIN_FALHA")
                .param("size", "1")
                .header(HttpHeaders.AUTHORIZATION, bearer))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo.length()").value(1))
            .andExpect(jsonPath("$.conteudo[0].tipo").value("LOGIN_FALHA"))
            .andExpect(jsonPath("$.conteudo[0].enderecoOrigem").value("127.0.0.1"))
            .andExpect(jsonPath("$.totalElementos").value(2))
            .andExpect(jsonPath("$.totalPaginas").value(2));

        mockMvc.perform(get("/api/auditoria-seguranca")
                .header(HttpHeaders.AUTHORIZATION, bearer))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo[0].tipo").value("LOGIN_SUCESSO"))
            .andExpect(jsonPath("$.totalElementos").value(3));
    }

    @Test
    void naoDeveExporOHashDoLoginNaConsulta() throws Exception {
        loginEsperandoNaoAutorizado("login.protegido", SENHA_INCORRETA);
        String chave = buscarProtecao().getChaveLogin();

        String corpo = mockMvc.perform(get("/api/auditoria-seguranca")
                .header(HttpHeaders.AUTHORIZATION, bearer("admin.auditoria")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.conteudo[0].identificadorHash").doesNotExist())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertFalse(corpo.contains(chave));
    }

    @Test
    void deveRejeitarOrdenacaoPorCampoNaoPermitido() throws Exception {

        mockMvc.perform(get("/api/auditoria-seguranca")
                .param("sort", "identificadorHash,asc")
                .header(HttpHeaders.AUTHORIZATION, bearer("admin.auditoria")))
            .andExpect(status().isBadRequest());
    }
}
