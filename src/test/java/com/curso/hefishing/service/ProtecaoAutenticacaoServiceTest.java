package com.curso.hefishing.service;

import com.curso.hefishing.config.ProtecaoAutenticacaoProperties;
import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.ProtecaoAutenticacao;
import com.curso.hefishing.domain.TipoEventoSeguranca;
import com.curso.hefishing.repository.ContaAcessoRepository;
import com.curso.hefishing.repository.EventoSegurancaRepository;
import com.curso.hefishing.repository.PessoaRepository;
import com.curso.hefishing.repository.ProtecaoAutenticacaoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProtecaoAutenticacaoServiceTest {

    private static final Instant INICIO = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private static final String ORIGEM = "127.0.0.1";

    private static final ProtecaoAutenticacaoProperties POLITICA =
            new ProtecaoAutenticacaoProperties(
                    5,
                    Duration.ofMinutes(15),
                    Duration.ofMinutes(15)
            );

    @Autowired
    private ProtecaoAutenticacaoRepository protecaoRepository;

    @Autowired
    private EventoSegurancaRepository eventoRepository;

    @Autowired
    private ContaAcessoRepository contaRepository;

    @Autowired
    private PessoaRepository pessoaRepository;

    private ProtecaoAutenticacaoService servicoEm(Instant instante) {
        Clock clock = Clock.fixed(instante, ZoneOffset.UTC);

        return new ProtecaoAutenticacaoService(
                protecaoRepository,
                contaRepository,
                new AuditoriaSegurancaService(eventoRepository, clock),
                POLITICA,
                clock
        );
    }

    private ContaAcesso criarConta() {
        Pessoa pessoa = pessoaRepository.save(
                new Pessoa("Heytor Eduardo", "heytor@example.com",
                        "52998224725", LocalDate.now())
        );

        return contaRepository.save(new ContaAcesso(pessoa, "heytor", "{bcrypt}hash"));
    }

    private ProtecaoAutenticacao buscarProtecao() {
        return protecaoRepository.findAll().stream()
                .findFirst()
                .orElseThrow();
    }

    @Test
    void devePermitirTentativaDeLoginSemHistorico() {
        assertTrue(servicoEm(INICIO).permitirTentativa("heytor", ORIGEM));
        assertEquals(0, protecaoRepository.count());
        assertEquals(0, eventoRepository.count());
    }

    @Test
    void deveBloquearNaQuintaFalhaERecusarSemNovaFalha() {
        ProtecaoAutenticacaoService servico = servicoEm(INICIO);

        for (int tentativa = 1; tentativa <= 5; tentativa++) {
            assertTrue(servico.permitirTentativa("heytor", ORIGEM));
            servico.registrarFalha("heytor", ORIGEM);
        }

        assertFalse(servico.permitirTentativa("heytor", ORIGEM));
        assertEquals(5, buscarProtecao().getFalhasConsecutivas());
        assertEquals(5, eventoRepository.countByTipo(TipoEventoSeguranca.LOGIN_FALHA));
        assertEquals(1, eventoRepository.countByTipo(
                TipoEventoSeguranca.BLOQUEIO_TEMPORARIO_ATIVADO));
        assertEquals(1, eventoRepository.countByTipo(
                TipoEventoSeguranca.LOGIN_RECUSADO_BLOQUEIO));
    }

    @Test
    void deveLiberarExatamenteQuandoOBloqueioTermina() {
        for (int tentativa = 1; tentativa <= 5; tentativa++) {
            servicoEm(INICIO).registrarFalha("heytor", ORIGEM);
        }

        assertFalse(servicoEm(INICIO.plus(Duration.ofMinutes(15)).minusMillis(1))
                .permitirTentativa("heytor", ORIGEM));
        assertTrue(servicoEm(INICIO.plus(Duration.ofMinutes(15)))
                .permitirTentativa("heytor", ORIGEM));
    }

    @Test
    void deveUsarAMesmaChaveParaLoginEmMaiusculasEComEspacos() {
        servicoEm(INICIO).registrarFalha("HEYTOR", ORIGEM);
        servicoEm(INICIO).registrarFalha("  heytor ", ORIGEM);

        assertEquals(1, protecaoRepository.count());
        assertEquals(2, buscarProtecao().getFalhasConsecutivas());
    }

    @Test
    void naoDevePersistirOLoginEmTextoAbertoNaProtecaoNemNosEventos() {
        criarConta();

        servicoEm(INICIO).registrarFalha("Heytor", ORIGEM);

        assertEquals(64, buscarProtecao().getChaveLogin().length());
        assertFalse(buscarProtecao().getChaveLogin().contains("heytor"));
        eventoRepository.findAll().forEach(evento -> {
            assertEquals(buscarProtecao().getChaveLogin(),
                    evento.getIdentificadorHash());
            assertEquals(ORIGEM, evento.getEnderecoOrigem());
        });
    }

    @Test
    void deveAssociarOEventoAContaQuandoOLoginExiste() {
        ContaAcesso conta = criarConta();

        servicoEm(INICIO).registrarFalha("heytor", ORIGEM);
        servicoEm(INICIO).registrarFalha("ninguem", ORIGEM);

        assertEquals(1, eventoRepository.findAll().stream()
                .filter(evento -> conta.getId().equals(evento.getAlvoContaId()))
                .count());
        assertEquals(1, eventoRepository.findAll().stream()
                .filter(evento -> evento.getAlvoContaId() == null)
                .count());
    }

    @Test
    void deveLimparFalhasEAuditarNoSucesso() {
        criarConta();
        ProtecaoAutenticacaoService servico = servicoEm(INICIO);

        for (int tentativa = 1; tentativa <= 5; tentativa++) {
            servico.registrarFalha("heytor", ORIGEM);
        }

        servicoEm(INICIO.plus(Duration.ofMinutes(15))).registrarSucesso("heytor", ORIGEM);

        assertEquals(0, buscarProtecao().getFalhasConsecutivas());
        assertNull(buscarProtecao().getBloqueadaAte());
        assertEquals(1, eventoRepository.countByTipo(TipoEventoSeguranca.LOGIN_SUCESSO));
        assertTrue(servico.permitirTentativa("heytor", ORIGEM));
    }

    @Test
    void deveExigirLogin() {
        ProtecaoAutenticacaoService servico = servicoEm(INICIO);

        assertThrows(IllegalArgumentException.class,
                () -> servico.permitirTentativa(" ", ORIGEM));
        assertThrows(IllegalArgumentException.class,
                () -> servico.registrarFalha(null, ORIGEM));
    }
}
