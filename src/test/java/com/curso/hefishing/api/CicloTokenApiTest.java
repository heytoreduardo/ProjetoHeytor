package com.curso.hefishing.api;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.MotivoRevogacaoRefreshToken;
import com.curso.hefishing.domain.Pessoa;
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
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class CicloTokenApiTest {

    private static final String SENHA = "isca-viva-no-rio-2026";

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private ContaAcessoRepository contaAcessoRepository;

    @Autowired
    private SessaoRefreshTokenRepository sessaoRepository;

    @Autowired
    private EventoSegurancaRepository eventoRepository;

    @Autowired
    private ProtecaoAutenticacaoRepository protecaoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    private MockMvc mockMvc;

    private Pessoa pessoa;
    private ContaAcesso conta;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .apply(springSecurity())
            .build();

        pessoa = pessoaRepository.saveAndFlush(
            new Pessoa("Heytor Eduardo", "ciclo.token@example.com",
                "52998224725", LocalDate.now())
        );
        conta = contaAcessoRepository.saveAndFlush(
            new ContaAcesso(pessoa, "ciclo.token", passwordEncoder.encode(SENHA))
        );
    }

    @AfterEach
    void limparCenario() {
        eventoRepository.deleteAll();
        protecaoRepository.deleteAll();
        sessaoRepository.deleteAll();
        contaAcessoRepository.deleteById(conta.getId());
        pessoaRepository.deleteById(pessoa.getId());
    }

    private record Tokens(String accessToken, String refreshToken) {
    }

    private Tokens lerTokens(String resposta) {
        return new Tokens(
            JsonPath.read(resposta, "$.accessToken"),
            JsonPath.read(resposta, "$.refreshToken")
        );
    }

    private Tokens autenticar() throws Exception {
        String resposta = mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "login": "ciclo.token",
                            "senha": "%s"
                        }
                        """.formatted(SENHA)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshTokenExpiresAt").isString())
            .andReturn()
            .getResponse()
            .getContentAsString();

        return lerTokens(resposta);
    }

    private String corpoRefresh(String refreshToken) {
        return """
                {
                    "refreshToken": "%s"
                }
                """.formatted(refreshToken);
    }

    private Tokens renovar(String refreshToken) throws Exception {
        String resposta = mockMvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoRefresh(refreshToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andReturn()
            .getResponse()
            .getContentAsString();

        return lerTokens(resposta);
    }

    private void renovarEsperandoNaoAutorizado(String refreshToken) throws Exception {
        mockMvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoRefresh(refreshToken)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Refresh token inválido ou expirado"));
    }

    @Test
    void deveRotacionarORefreshTokenERevogarAFamiliaNaReutilizacao() throws Exception {
        Tokens primeiro = autenticar();

        assertNotNull(jwtDecoder.decode(primeiro.accessToken()).getClaimAsString("sid"));

        Tokens segundo = renovar(primeiro.refreshToken());

        assertNotEquals(primeiro.refreshToken(), segundo.refreshToken());
        assertNotEquals(primeiro.accessToken(), segundo.accessToken());

        renovarEsperandoNaoAutorizado(primeiro.refreshToken());
        renovarEsperandoNaoAutorizado(segundo.refreshToken());

        assertTrue(sessaoRepository.findAll().stream().allMatch(sessao ->
            sessao.getMotivoRevogacao() == MotivoRevogacaoRefreshToken.REUTILIZACAO));
    }

    @Test
    void naoDeveGuardarORefreshTokenOriginalNoBanco() throws Exception {
        Tokens tokens = autenticar();

        assertTrue(sessaoRepository.findAll().stream().noneMatch(sessao ->
            sessao.getTokenHash().equals(tokens.refreshToken())));
    }

    @Test
    void deveImpedirRenovacaoAposLogoutSemInvalidarOAccessTokenEmitido() throws Exception {
        Tokens tokens = autenticar();

        mockMvc.perform(post("/api/autenticacao/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoRefresh(tokens.refreshToken())))
            .andExpect(status().isNoContent());

        renovarEsperandoNaoAutorizado(tokens.refreshToken());

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.accessToken()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.login").value("ciclo.token"));
    }

    @Test
    void deveAceitarLogoutDeTokenDesconhecidoSemRevelarSuaExistencia() throws Exception {

        mockMvc.perform(post("/api/autenticacao/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoRefresh("token-que-nao-existe")))
            .andExpect(status().isNoContent());
    }

    @Test
    void deveEncerrarTodasAsSessoesDaContaAutenticada() throws Exception {
        Tokens primeira = autenticar();
        Tokens segunda = autenticar();

        mockMvc.perform(post("/api/autenticacao/logout-todos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + primeira.accessToken()))
            .andExpect(status().isNoContent());

        renovarEsperandoNaoAutorizado(primeira.refreshToken());
        renovarEsperandoNaoAutorizado(segunda.refreshToken());

        assertTrue(sessaoRepository.findAll().stream().allMatch(sessao ->
            sessao.getMotivoRevogacao() == MotivoRevogacaoRefreshToken.LOGOUT_GLOBAL));
    }

    @Test
    void deveExigirTokenDeAcessoNoLogoutGlobal() throws Exception {

        mockMvc.perform(post("/api/autenticacao/logout-todos"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void naoDeveRenovarQuandoAContaForBloqueadaDepoisDoLogin() throws Exception {
        Tokens tokens = autenticar();

        conta.bloquear();
        contaAcessoRepository.saveAndFlush(conta);

        renovarEsperandoNaoAutorizado(tokens.refreshToken());

        assertTrue(sessaoRepository.findAll().stream().allMatch(sessao ->
            sessao.getMotivoRevogacao() == MotivoRevogacaoRefreshToken.CONTA_INATIVA));

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.accessToken()))
            .andExpect(status().isOk());
    }

    @Test
    void deveRejeitarRefreshTokenEmBrancoOuAusente() throws Exception {

        for (String json : new String[] {"{}", "{\"refreshToken\": \"  \"}"}) {
            mockMvc.perform(post("/api/autenticacao/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.refreshToken")
                    .value("Refresh token é obrigatório"));
        }
    }

    @Test
    void deveRejeitarRefreshDeTokenDesconhecido() throws Exception {

        renovarEsperandoNaoAutorizado("token-que-nao-existe");
    }
}
