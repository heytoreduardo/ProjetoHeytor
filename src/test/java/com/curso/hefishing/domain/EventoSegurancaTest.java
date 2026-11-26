package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class EventoSegurancaTest {

    private static final Instant AGORA = Instant.parse("2026-11-26T12:00:00Z");

    @Test
    void deveCriarEventoComTodosOsCampos() {
        EventoSeguranca evento = new EventoSeguranca(
                TipoEventoSeguranca.LOGIN_FALHA,
                AGORA,
                1L,
                2L,
                "b".repeat(64),
                " 127.0.0.1 "
        );

        assertEquals(TipoEventoSeguranca.LOGIN_FALHA, evento.getTipo());
        assertEquals(AGORA, evento.getOcorridoEm());
        assertEquals(1L, evento.getAtorContaId());
        assertEquals(2L, evento.getAlvoContaId());
        assertEquals("b".repeat(64), evento.getIdentificadorHash());
        assertEquals("127.0.0.1", evento.getEnderecoOrigem());
    }

    @Test
    void deveAceitarEventoSemContaIdentificadorNemOrigem() {
        EventoSeguranca evento = new EventoSeguranca(
                TipoEventoSeguranca.REFRESH_FALHA, AGORA, null, null, null, " ");

        assertNull(evento.getAtorContaId());
        assertNull(evento.getAlvoContaId());
        assertNull(evento.getIdentificadorHash());
        assertNull(evento.getEnderecoOrigem());
    }

    @Test
    void deveExigirTipoEInstante() {
        assertThrows(NullPointerException.class, () -> new EventoSeguranca(
                null, AGORA, null, null, null, null));
        assertThrows(NullPointerException.class, () -> new EventoSeguranca(
                TipoEventoSeguranca.LOGOUT, null, null, null, null, null));
    }

    @Test
    void deveRejeitarIdentificadorForaDoFormatoSha256() {
        assertThrows(IllegalArgumentException.class, () -> new EventoSeguranca(
                TipoEventoSeguranca.LOGIN_FALHA, AGORA, null, null, "heytor", null));
        assertThrows(IllegalArgumentException.class, () -> new EventoSeguranca(
                TipoEventoSeguranca.LOGIN_FALHA, AGORA, null, null, "B".repeat(64), null));
    }

    @Test
    void deveRejeitarOrigemComQuebraDeLinhaOuMuitoLonga() {
        assertThrows(IllegalArgumentException.class, () -> new EventoSeguranca(
                TipoEventoSeguranca.LOGIN_FALHA, AGORA, null, null, null,
                "127.0.0.1\nLOGIN_SUCESSO"));
        assertThrows(IllegalArgumentException.class, () -> new EventoSeguranca(
                TipoEventoSeguranca.LOGIN_FALHA, AGORA, null, null, null,
                "127.0.0.1\rfalso"));
        assertThrows(IllegalArgumentException.class, () -> new EventoSeguranca(
                TipoEventoSeguranca.LOGIN_FALHA, AGORA, null, null, null,
                "1".repeat(46)));
    }
}
