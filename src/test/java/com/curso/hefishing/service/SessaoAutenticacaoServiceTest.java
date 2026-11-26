package com.curso.hefishing.service;

import com.curso.hefishing.config.JwtProperties;
import com.curso.hefishing.config.RefreshTokenProperties;
import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.MotivoRevogacaoRefreshToken;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.SessaoRefreshToken;
import com.curso.hefishing.repository.ContaAcessoRepository;
import com.curso.hefishing.repository.EventoSegurancaRepository;
import com.curso.hefishing.repository.PessoaRepository;
import com.curso.hefishing.repository.SessaoRefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SessaoAutenticacaoServiceTest {

    private static final Instant INICIO = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    private static final RefreshTokenProperties LIMITES = new RefreshTokenProperties(
            Duration.ofMinutes(30),
            Duration.ofHours(8)
    );

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private ContaAcessoRepository contaRepository;

    @Autowired
    private SessaoRefreshTokenRepository sessaoRepository;

    @Autowired
    private EventoSegurancaRepository eventoRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtProperties jwtProperties;

    private ContaAcesso conta;

    private SessaoAutenticacaoService servicoEm(Instant instante) {
        Clock clock = Clock.fixed(instante, ZoneOffset.UTC);

        return new SessaoAutenticacaoService(
                sessaoRepository,
                contaRepository,
                new TokenService(jwtEncoder, jwtProperties, clock),
                LIMITES,
                new AuditoriaSegurancaService(eventoRepository, clock),
                clock
        );
    }

    private Authentication autenticarConta() {
        Pessoa pessoa = pessoaRepository.save(
                new Pessoa("Heytor Eduardo", "heytor@example.com",
                        "52998224725", LocalDate.now())
        );
        conta = contaRepository.save(new ContaAcesso(pessoa, "heytor", "{bcrypt}hash"));

        return UsernamePasswordAuthenticationToken.authenticated(
                "heytor",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_OPERADOR"))
        );
    }

    private SessaoRefreshToken buscarSessaoDaConta(int posicao) {
        return sessaoRepository.findAll().stream()
                .filter(sessao -> sessao.getConta().getId().equals(conta.getId()))
                .sorted((a, b) -> a.getId().compareTo(b.getId()))
                .toList()
                .get(posicao);
    }

    @Test
    void deveIniciarSessaoGuardandoApenasOHashDoRefreshToken() {
        Authentication authentication = autenticarConta();

        TokensAutenticacao tokens = servicoEm(INICIO).iniciar(authentication);

        SessaoRefreshToken sessao = buscarSessaoDaConta(0);
        assertNotEquals(tokens.refreshToken(), sessao.getTokenHash());
        assertEquals(64, sessao.getTokenHash().length());
        assertEquals(INICIO.plus(Duration.ofHours(8)), sessao.getExpiraEm());
        assertEquals(sessao.getExpiraEm(), tokens.refreshTokenExpiraEm());
        assertEquals(
                sessao.getFamiliaId(),
                jwtDecoder.decode(tokens.acesso().valor()).getClaimAsString("sid")
        );
    }

    @Test
    void deveRotacionarMantendoFamiliaELimiteAbsoluto() {
        Authentication authentication = autenticarConta();
        TokensAutenticacao primeiro = servicoEm(INICIO).iniciar(authentication);

        TokensAutenticacao segundo = servicoEm(INICIO.plus(Duration.ofMinutes(10)))
                .renovar(primeiro.refreshToken());

        assertNotEquals(primeiro.refreshToken(), segundo.refreshToken());
        assertEquals(primeiro.refreshTokenExpiraEm(), segundo.refreshTokenExpiraEm());
        assertEquals(2, sessaoRepository.count());
        SessaoRefreshToken antiga = buscarSessaoDaConta(0);
        SessaoRefreshToken nova = buscarSessaoDaConta(1);
        assertTrue(antiga.foiUtilizada());
        assertFalse(nova.foiUtilizada());
        assertEquals(antiga.getFamiliaId(), nova.getFamiliaId());
    }

    @Test
    void deveRevogarAFamiliaQuandoOTokenForReutilizado() {
        Authentication authentication = autenticarConta();
        TokensAutenticacao primeiro = servicoEm(INICIO).iniciar(authentication);
        servicoEm(INICIO.plusSeconds(60)).renovar(primeiro.refreshToken());

        assertThrows(
                RefreshTokenInvalidoException.class,
                () -> servicoEm(INICIO.plusSeconds(120)).renovar(primeiro.refreshToken())
        );

        assertEquals(MotivoRevogacaoRefreshToken.REUTILIZACAO,
                buscarSessaoDaConta(0).getMotivoRevogacao());
        assertEquals(MotivoRevogacaoRefreshToken.REUTILIZACAO,
                buscarSessaoDaConta(1).getMotivoRevogacao());
    }

    @Test
    void deveRevogarPorInatividadeNoLimite() {
        Authentication authentication = autenticarConta();
        TokensAutenticacao tokens = servicoEm(INICIO).iniciar(authentication);

        assertThrows(
                RefreshTokenInvalidoException.class,
                () -> servicoEm(INICIO.plus(Duration.ofMinutes(30)))
                        .renovar(tokens.refreshToken())
        );

        assertEquals(MotivoRevogacaoRefreshToken.INATIVIDADE,
                buscarSessaoDaConta(0).getMotivoRevogacao());
    }

    @Test
    void deveManterASessaoAtivaAntesDoLimiteDeInatividade() {
        Authentication authentication = autenticarConta();
        TokensAutenticacao tokens = servicoEm(INICIO).iniciar(authentication);

        assertDoesNotThrow(() -> servicoEm(INICIO.plus(Duration.ofMinutes(29)))
                .renovar(tokens.refreshToken()));
    }

    @Test
    void deveRevogarPorExpiracaoAbsolutaMesmoComAtividadeRecente() {
        Authentication authentication = autenticarConta();
        TokensAutenticacao tokens = servicoEm(INICIO).iniciar(authentication);
        Instant instante = INICIO;

        for (int renovacao = 0; renovacao < 19; renovacao++) {
            instante = instante.plus(Duration.ofMinutes(25));
            tokens = servicoEm(instante).renovar(tokens.refreshToken());
        }

        String ultimo = tokens.refreshToken();

        assertThrows(
                RefreshTokenInvalidoException.class,
                () -> servicoEm(INICIO.plus(Duration.ofHours(8))).renovar(ultimo)
        );

        assertEquals(MotivoRevogacaoRefreshToken.EXPIRACAO_ABSOLUTA,
                buscarSessaoDaConta(19).getMotivoRevogacao());
    }

    @Test
    void naoDeveRenovarQuandoAContaForBloqueadaDepoisDoLogin() {
        Authentication authentication = autenticarConta();
        TokensAutenticacao tokens = servicoEm(INICIO).iniciar(authentication);
        conta.bloquear();
        contaRepository.saveAndFlush(conta);

        assertThrows(
                RefreshTokenInvalidoException.class,
                () -> servicoEm(INICIO.plusSeconds(60)).renovar(tokens.refreshToken())
        );

        assertEquals(MotivoRevogacaoRefreshToken.CONTA_INATIVA,
                buscarSessaoDaConta(0).getMotivoRevogacao());
    }

    @Test
    void deveRejeitarTokenDesconhecidoOuEmBranco() {
        autenticarConta();
        SessaoAutenticacaoService servico = servicoEm(INICIO);

        assertThrows(RefreshTokenInvalidoException.class,
                () -> servico.renovar("token-que-nao-existe"));
        assertThrows(RefreshTokenInvalidoException.class,
                () -> servico.renovar(" "));
        assertThrows(RefreshTokenInvalidoException.class,
                () -> servico.renovar(null));
    }

    @Test
    void deveEncerrarAFamiliaNoLogoutSemFalharParaTokenDesconhecido() {
        Authentication authentication = autenticarConta();
        TokensAutenticacao tokens = servicoEm(INICIO).iniciar(authentication);
        SessaoAutenticacaoService servico = servicoEm(INICIO.plusSeconds(60));

        servico.encerrar(tokens.refreshToken());
        servico.encerrar("token-que-nao-existe");

        assertEquals(MotivoRevogacaoRefreshToken.LOGOUT,
                buscarSessaoDaConta(0).getMotivoRevogacao());
        assertThrows(RefreshTokenInvalidoException.class,
                () -> servico.renovar(tokens.refreshToken()));
    }

    @Test
    void deveEncerrarTodasAsSessoesDaConta() {
        Authentication authentication = autenticarConta();
        servicoEm(INICIO).iniciar(authentication);
        servicoEm(INICIO).iniciar(authentication);

        servicoEm(INICIO.plusSeconds(60)).encerrarTodas("heytor");

        assertEquals(MotivoRevogacaoRefreshToken.LOGOUT_GLOBAL,
                buscarSessaoDaConta(0).getMotivoRevogacao());
        assertEquals(MotivoRevogacaoRefreshToken.LOGOUT_GLOBAL,
                buscarSessaoDaConta(1).getMotivoRevogacao());
    }
}
