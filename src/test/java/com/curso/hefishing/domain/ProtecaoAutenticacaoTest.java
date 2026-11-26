package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ProtecaoAutenticacaoTest {

    private static final Instant INICIO = Instant.parse("2026-11-26T12:00:00Z");
    private static final String CHAVE = "a".repeat(64);
    private static final int MAXIMO = 5;
    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final Duration BLOQUEIO = Duration.ofMinutes(15);

    private boolean falhar(ProtecaoAutenticacao protecao, Instant instante) {
        return protecao.registrarFalha(instante, MAXIMO, JANELA, BLOQUEIO);
    }

    @Test
    void deveCriarProtecaoSemFalhasNemBloqueio() {
        ProtecaoAutenticacao protecao = new ProtecaoAutenticacao(CHAVE);

        assertEquals(CHAVE, protecao.getChaveLogin());
        assertEquals(0, protecao.getFalhasConsecutivas());
        assertNull(protecao.getBloqueadaAte());
        assertFalse(protecao.estaBloqueada(INICIO));
    }

    @Test
    void deveExigirChaveNoFormatoSha256Hexadecimal() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacao(null));
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacao("heytor"));
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacao("A".repeat(64)));
    }

    @Test
    void deveBloquearExatamenteNaQuintaFalha() {
        ProtecaoAutenticacao protecao = new ProtecaoAutenticacao(CHAVE);

        for (int tentativa = 1; tentativa < MAXIMO; tentativa++) {
            assertFalse(falhar(protecao, INICIO.plusSeconds(tentativa)));
            assertFalse(protecao.estaBloqueada(INICIO.plusSeconds(tentativa)));
        }

        assertTrue(falhar(protecao, INICIO.plusSeconds(MAXIMO)));
        assertTrue(protecao.estaBloqueada(INICIO.plusSeconds(MAXIMO)));
        assertEquals(MAXIMO, protecao.getFalhasConsecutivas());
    }

    @Test
    void deveLiberarAoAtingirOFimDoBloqueio() {
        ProtecaoAutenticacao protecao = new ProtecaoAutenticacao(CHAVE);

        for (int tentativa = 1; tentativa <= MAXIMO; tentativa++) {
            falhar(protecao, INICIO);
        }

        assertTrue(protecao.estaBloqueada(INICIO.plus(BLOQUEIO).minusMillis(1)));
        assertFalse(protecao.estaBloqueada(INICIO.plus(BLOQUEIO)));
    }

    @Test
    void deveReiniciarAContagemQuandoAJanelaExpira() {
        ProtecaoAutenticacao protecao = new ProtecaoAutenticacao(CHAVE);

        for (int tentativa = 1; tentativa < MAXIMO; tentativa++) {
            falhar(protecao, INICIO);
        }

        assertFalse(falhar(protecao, INICIO.plus(JANELA)));
        assertEquals(1, protecao.getFalhasConsecutivas());
        assertEquals(INICIO.plus(JANELA), protecao.getJanelaIniciadaEm());
    }

    @Test
    void deveManterAContagemAteOUltimoInstanteDaJanela() {
        ProtecaoAutenticacao protecao = new ProtecaoAutenticacao(CHAVE);

        falhar(protecao, INICIO);
        falhar(protecao, INICIO.plus(JANELA).minusMillis(1));

        assertEquals(2, protecao.getFalhasConsecutivas());
    }

    @Test
    void deveLimparFalhasEBloqueioNoSucesso() {
        ProtecaoAutenticacao protecao = new ProtecaoAutenticacao(CHAVE);

        for (int tentativa = 1; tentativa <= MAXIMO; tentativa++) {
            falhar(protecao, INICIO);
        }

        protecao.registrarSucesso();

        assertEquals(0, protecao.getFalhasConsecutivas());
        assertNull(protecao.getJanelaIniciadaEm());
        assertNull(protecao.getBloqueadaAte());
        assertFalse(protecao.estaBloqueada(INICIO));
    }

    @Test
    void deveRejeitarPoliticaInvalida() {
        ProtecaoAutenticacao protecao = new ProtecaoAutenticacao(CHAVE);

        assertThrows(IllegalArgumentException.class,
                () -> protecao.registrarFalha(INICIO, 0, JANELA, BLOQUEIO));
        assertThrows(IllegalArgumentException.class,
                () -> protecao.registrarFalha(INICIO, MAXIMO, Duration.ZERO, BLOQUEIO));
        assertThrows(IllegalArgumentException.class,
                () -> protecao.registrarFalha(INICIO, MAXIMO, JANELA, Duration.ofMinutes(-1)));
        assertThrows(NullPointerException.class,
                () -> protecao.registrarFalha(null, MAXIMO, JANELA, BLOQUEIO));
        assertThrows(NullPointerException.class,
                () -> protecao.estaBloqueada(null));
    }
}
