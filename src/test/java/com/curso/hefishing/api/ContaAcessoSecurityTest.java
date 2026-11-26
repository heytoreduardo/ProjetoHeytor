package com.curso.hefishing.api;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.PerfilAcesso;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.StatusContaAcesso;
import com.curso.hefishing.repository.ContaAcessoRepository;
import com.curso.hefishing.repository.PessoaRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

    private static final String JSON_PESSOA = """
            {
                "nome": "Bruno Pescador",
                "email": "bruno@example.com",
                "cpf": "39053344705"
            }
            """;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private ContaAcessoRepository contaAcessoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtEncoder jwtEncoder;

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
        return criarConta(login, "52998224725");
    }

    private ContaAcesso criarConta(String login, String cpf) {
        Pessoa pessoa = criarPessoa(login + "@example.com", cpf);

        return contaAcessoRepository.save(
            new ContaAcesso(pessoa, login, passwordEncoder.encode(SENHA))
        );
    }

    private ContaAcesso criarAdministrador(String login) {
        ContaAcesso conta = criarConta(login, "11144477735");
        conta.concederPerfil(PerfilAcesso.ADMINISTRADOR);

        return conta;
    }

    private String login(String login, String senha) throws Exception {
        String resposta = mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "login": "%s",
                            "senha": "%s"
                        }
                        """.formatted(login, senha)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        return JsonPath.read(resposta, "$.accessToken");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String tokenAssinado(
            JwtEncoder encoder,
            String emissor,
            Instant emitidoEm,
            Instant expiraEm) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(emissor)
            .issuedAt(emitidoEm)
            .expiresAt(expiraEm)
            .subject("heytor")
            .id(UUID.randomUUID().toString())
            .build();

        return encoder
            .encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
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
            .andExpect(header().exists("WWW-Authenticate"));
    }

    @Test
    void deveExigirAutenticacaoParaCadastrarPessoa() throws Exception {

        mockMvc.perform(post("/api/pessoas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON_PESSOA))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void devePermitirOperadorCadastrarPessoa() throws Exception {
        criarConta("heytor");

        mockMvc.perform(post("/api/pessoas")
                .header(HttpHeaders.AUTHORIZATION, bearer(login("heytor", SENHA)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON_PESSOA))
            .andExpect(status().isCreated());
    }

    @Test
    void deveCadastrarContaGuardandoHashSemExporSenha() throws Exception {
        criarAdministrador("administrador");
        String token = login("administrador", SENHA);
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");

        String json = """
                {
                    "pessoaId": %d,
                    "login": "Heytor.Eduardo",
                    "senha": "%s"
                }
                """.formatted(pessoa.getId(), SENHA);

        mockMvc.perform(post("/api/contas-acesso")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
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
        criarAdministrador("administrador");
        String token = login("administrador", SENHA);
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");

        String json = """
                {
                    "pessoaId": %d,
                    "login": "heytor",
                    "senha": "curta"
                }
                """.formatted(pessoa.getId());

        mockMvc.perform(post("/api/contas-acesso")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.senha")
                .value("Senha deve possuir entre 12 e 72 caracteres"));
    }

    @Test
    void deveEmitirTokenBearerNoLogin() throws Exception {
        criarConta("heytor");

        mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "login": "Heytor",
                            "senha": "%s"
                        }
                        """.formatted(SENHA)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isString())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.expiresIn").value(1800))
            .andExpect(jsonPath("$.expiresAt").isString());
    }

    @Test
    void deveEmitirTokenComClaimsControladosPeloServidor() throws Exception {
        criarConta("heytor");

        Jwt jwt = jwtDecoder.decode(login("heytor", SENHA));

        assertEquals("https://hefishing.local", jwt.getIssuer().toString());
        assertEquals("heytor", jwt.getSubject());
        assertNotNull(jwt.getId());
        assertTrue(jwt.getExpiresAt().isAfter(jwt.getIssuedAt()));
        assertEquals(1800, jwt.getExpiresAt().getEpochSecond()
            - jwt.getIssuedAt().getEpochSecond());
        assertEquals(List.of("OPERADOR"), jwt.getClaimAsStringList("perfis"));
        assertFalse(jwt.getClaims().containsKey("senha"));
        assertFalse(jwt.getClaims().containsKey("senhaHash"));
    }

    @Test
    void deveConsultarPropriaContaComBearerValido() throws Exception {
        criarConta("heytor");
        String token = login("heytor", SENHA);

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.login").value("heytor"))
            .andExpect(jsonPath("$.perfis[0]").value("OPERADOR"))
            .andExpect(jsonPath("$.senha").doesNotExist())
            .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void deveAcessarRotaProtegidaDeNegocioComBearerValido() throws Exception {
        criarConta("heytor");
        String token = login("heytor", SENHA);

        mockMvc.perform(get("/api/produtos")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk());
    }

    @Test
    void deveRetornar401NoLoginComSenhaErradaOuLoginInexistente() throws Exception {
        criarConta("heytor");

        String senhaErrada = """
                {
                    "login": "heytor",
                    "senha": "senha-errada-2026"
                }
                """;

        String loginInexistente = """
                {
                    "login": "ninguem",
                    "senha": "%s"
                }
                """.formatted(SENHA);

        for (String json : new String[] {senhaErrada, loginInexistente}) {
            mockMvc.perform(post("/api/autenticacao/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Login ou senha inválidos"));
        }
    }

    @Test
    void deveRetornar401NoLoginQuandoContaEstaBloqueada() throws Exception {
        ContaAcesso conta = criarConta("heytor");
        conta.bloquear();

        mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "login": "heytor",
                            "senha": "%s"
                        }
                        """.formatted(SENHA)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Login ou senha inválidos"));
    }

    @Test
    void deveRetornar401NoLoginQuandoPessoaEstaInativa() throws Exception {
        ContaAcesso conta = criarConta("heytor");
        conta.getPessoa().inativar();

        mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "login": "heytor",
                            "senha": "%s"
                        }
                        """.formatted(SENHA)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRetornar400NoLoginComCamposVazios() throws Exception {

        mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "login": "",
                            "senha": ""
                        }
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.login").value("Login é obrigatório"))
            .andExpect(jsonPath("$.fields.senha").value("Senha é obrigatória"));
    }

    @Test
    void deveRejeitarBasicEmRotaProtegida() throws Exception {
        criarConta("heytor");

        mockMvc.perform(get("/api/contas-acesso/me")
                .with(httpBasic("heytor", SENHA)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarTokenAlteradoOuMalformado() throws Exception {
        criarConta("heytor");
        String token = login("heytor", SENHA);
        String[] partes = token.split("\\.");
        String payloadAlterado = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"sub\":\"outra.pessoa\"}".getBytes());
        String adulterado = partes[0] + "." + payloadAlterado + "." + partes[2];

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, bearer(adulterado)))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, bearer("nao-e-um-jwt")))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarTokenExpirado() throws Exception {
        criarConta("heytor");
        String token = tokenAssinado(
            jwtEncoder,
            "https://hefishing.local",
            Instant.now().minusSeconds(7200),
            Instant.now().minusSeconds(3600));

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarTokenDeOutroEmissor() throws Exception {
        criarConta("heytor");
        String token = tokenAssinado(
            jwtEncoder,
            "https://outro-emissor.local",
            Instant.now(),
            Instant.now().plusSeconds(1800));

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarTokenAssinadoComOutraChave() throws Exception {
        criarConta("heytor");
        byte[] outraChave = new byte[32];
        Arrays.fill(outraChave, (byte) 7);
        JwtEncoder outroEncoder = NimbusJwtEncoder
            .withSecretKey(new SecretKeySpec(outraChave, "HmacSHA256"))
            .algorithm(MacAlgorithm.HS256)
            .build();
        String token = tokenAssinado(
            outroEncoder,
            "https://hefishing.local",
            Instant.now(),
            Instant.now().plusSeconds(1800));

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveManterTokenJaEmitidoValidoDepoisDoBloqueioDaConta() throws Exception {
        ContaAcesso conta = criarConta("heytor");
        String token = login("heytor", SENHA);

        conta.bloquear();

        mockMvc.perform(get("/api/contas-acesso/me")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "login": "heytor",
                            "senha": "%s"
                        }
                        """.formatted(SENHA)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveAlterarSenhaEPassarARejeitarASenhaAnteriorNoLogin() throws Exception {
        criarConta("heytor");
        String token = login("heytor", SENHA);

        String json = """
                {
                    "senhaAtual": "%s",
                    "novaSenha": "molinete-leve-na-pedra-2026"
                }
                """.formatted(SENHA);

        mockMvc.perform(put("/api/contas-acesso/me/senha")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "login": "heytor",
                            "senha": "%s"
                        }
                        """.formatted(SENHA)))
            .andExpect(status().isUnauthorized());

        login("heytor", "molinete-leve-na-pedra-2026");
    }

    @Test
    void deveRetornar400QuandoSenhaAtualEstaIncorreta() throws Exception {
        criarConta("heytor");
        String token = login("heytor", SENHA);

        String json = """
                {
                    "senhaAtual": "senha-errada-2026",
                    "novaSenha": "molinete-leve-na-pedra-2026"
                }
                """;

        mockMvc.perform(put("/api/contas-acesso/me/senha")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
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

    @Test
    void deveEmitirTokenComPerfisDoAdministrador() throws Exception {
        criarAdministrador("administrador");

        Jwt jwt = jwtDecoder.decode(login("administrador", SENHA));

        assertEquals(
            List.of("ADMINISTRADOR", "OPERADOR"),
            jwt.getClaimAsStringList("perfis"));
    }

    @Test
    void deveNegarCriacaoDeContaSemTokenEParaOperador() throws Exception {
        criarConta("heytor");
        Pessoa pessoa = criarPessoa("bruno@example.com", "11144477735");
        String json = """
                {
                    "pessoaId": %d,
                    "login": "bruno",
                    "senha": "%s"
                }
                """.formatted(pessoa.getId(), SENHA);

        mockMvc.perform(post("/api/contas-acesso")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/contas-acesso")
                .header(HttpHeaders.AUTHORIZATION, bearer(login("heytor", SENHA)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isForbidden());
    }

    @Test
    void deveRestringirExclusaoAoAdministrador() throws Exception {
        criarConta("heytor");
        criarAdministrador("administrador");

        mockMvc.perform(delete("/api/produtos/999999"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/produtos/999999")
                .header(HttpHeaders.AUTHORIZATION, bearer(login("heytor", SENHA))))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/produtos/999999")
                .header(HttpHeaders.AUTHORIZATION,
                    bearer(login("administrador", SENHA))))
            .andExpect(status().isNotFound());
    }

    @Test
    void deveNegarRotaForaDaApiMesmoComTokenValido() throws Exception {
        criarAdministrador("administrador");

        mockMvc.perform(get("/rota-inexistente")
                .header(HttpHeaders.AUTHORIZATION,
                    bearer(login("administrador", SENHA))))
            .andExpect(status().isForbidden());
    }

    @Test
    void deveAlterarPerfisEExigirNovoLoginParaRefletirNoToken() throws Exception {
        criarAdministrador("administrador");
        ContaAcesso operador = criarConta("heytor");
        String tokenAntigo = login("heytor", SENHA);

        mockMvc.perform(put("/api/contas-acesso/{id}/perfis", operador.getId())
                .header(HttpHeaders.AUTHORIZATION,
                    bearer(login("administrador", SENHA)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "perfis": ["OPERADOR", "ADMINISTRADOR"]
                        }
                        """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.login").value("heytor"))
            .andExpect(jsonPath("$.perfis.length()").value(2));

        mockMvc.perform(put("/api/contas-acesso/{id}/status", operador.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(tokenAntigo))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"ATIVA\"}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/contas-acesso/{id}/status", operador.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(login("heytor", SENHA)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"ATIVA\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void deveNegarAlteracaoDePerfisParaOperadorESemToken() throws Exception {
        ContaAcesso operador = criarConta("heytor");
        String json = "{\"perfis\": [\"ADMINISTRADOR\"]}";

        mockMvc.perform(put("/api/contas-acesso/{id}/perfis", operador.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/contas-acesso/{id}/perfis", operador.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(login("heytor", SENHA)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isForbidden());
    }

    @Test
    void deveRetornar400QuandoPerfisSaoVaziosOuDesconhecidos() throws Exception {
        criarAdministrador("administrador");
        ContaAcesso operador = criarConta("heytor");
        String token = login("administrador", SENHA);

        for (String json : new String[] {
                "{\"perfis\": []}",
                "{\"perfis\": [\"SUPERUSUARIO\"]}"}) {
            mockMvc.perform(put("/api/contas-acesso/{id}/perfis", operador.getId())
                    .header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void deveBloquearOutraContaENegarBloqueioDaPropriaConta() throws Exception {
        ContaAcesso administrador = criarAdministrador("administrador");
        ContaAcesso operador = criarConta("heytor");
        String token = login("administrador", SENHA);

        mockMvc.perform(put("/api/contas-acesso/{id}/status", operador.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"BLOQUEADA\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("BLOQUEADA"));

        assertEquals(StatusContaAcesso.BLOQUEADA, operador.getStatus());

        mockMvc.perform(put("/api/contas-acesso/{id}/status", administrador.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"BLOQUEADA\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message")
                .value("O administrador não pode bloquear a própria conta"));
    }

    @Test
    void deveNegarRemocaoDoProprioPerfilAdministrativo() throws Exception {
        ContaAcesso administrador = criarAdministrador("administrador");

        mockMvc.perform(put("/api/contas-acesso/{id}/perfis", administrador.getId())
                .header(HttpHeaders.AUTHORIZATION,
                    bearer(login("administrador", SENHA)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"perfis\": [\"OPERADOR\"]}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar404AoAlterarContaInexistente() throws Exception {
        criarAdministrador("administrador");

        mockMvc.perform(put("/api/contas-acesso/{id}/status", 999999)
                .header(HttpHeaders.AUTHORIZATION,
                    bearer(login("administrador", SENHA)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"ATIVA\"}"))
            .andExpect(status().isNotFound());
    }
}
