package com.curso.hefishing.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenPropertiesTest {

    @Test
    void deveAceitarExpiracaoAbsolutaMaiorQueOIdleTimeout() {
        RefreshTokenProperties propriedades = new RefreshTokenProperties(
                Duration.ofMinutes(30),
                Duration.ofHours(8)
        );

        assertEquals(Duration.ofMinutes(30), propriedades.idleTimeout());
        assertEquals(Duration.ofHours(8), propriedades.absoluteExpiration());
    }

    @Test
    void deveRejeitarIdleTimeoutNuloZeradoOuNegativo() {
        Duration absoluta = Duration.ofHours(8);

        assertThrows(
                IllegalArgumentException.class,
                () -> new RefreshTokenProperties(null, absoluta)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new RefreshTokenProperties(Duration.ZERO, absoluta)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new RefreshTokenProperties(Duration.ofMinutes(-1), absoluta)
        );
    }

    @Test
    void deveRejeitarExpiracaoAbsolutaMenorOuIgualAoIdleTimeout() {
        Duration idle = Duration.ofMinutes(30);

        assertThrows(
                IllegalArgumentException.class,
                () -> new RefreshTokenProperties(idle, null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new RefreshTokenProperties(idle, idle)
        );
    }
}
