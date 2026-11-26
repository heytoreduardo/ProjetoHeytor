package com.curso.hefishing.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class ProtecaoAutenticacaoPropertiesTest {

    private static final Duration QUINZE_MINUTOS = Duration.ofMinutes(15);

    @Test
    void deveAceitarPoliticaValida() {
        ProtecaoAutenticacaoProperties propriedades = new ProtecaoAutenticacaoProperties(
                5, QUINZE_MINUTOS, QUINZE_MINUTOS);

        assertEquals(5, propriedades.maxFailedAttempts());
        assertEquals(QUINZE_MINUTOS, propriedades.failureWindow());
        assertEquals(QUINZE_MINUTOS, propriedades.lockDuration());
    }

    @Test
    void deveRejeitarMaximoDeFalhasNaoPositivo() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacaoProperties(0, QUINZE_MINUTOS, QUINZE_MINUTOS));
    }

    @Test
    void deveRejeitarJanelaNulaZeradaOuNegativa() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacaoProperties(5, null, QUINZE_MINUTOS));
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacaoProperties(5, Duration.ZERO, QUINZE_MINUTOS));
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacaoProperties(5, Duration.ofMinutes(-1), QUINZE_MINUTOS));
    }

    @Test
    void deveRejeitarDuracaoDeBloqueioNulaZeradaOuNegativa() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacaoProperties(5, QUINZE_MINUTOS, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacaoProperties(5, QUINZE_MINUTOS, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacaoProperties(5, QUINZE_MINUTOS, Duration.ofMinutes(-1)));
    }
}
