package com.curso.hefishing.config;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    private final JwtConfig jwtConfig = new JwtConfig();

    private JwtProperties propriedades(String secret) {
        return new JwtProperties(
                "https://hefishing.local",
                Duration.ofMinutes(30),
                secret
        );
    }

    @Test
    void deveCriarChaveHmacComPeloMenos32Bytes() {
        String secret = Base64.getEncoder().encodeToString(new byte[32]);

        SecretKey chave = jwtConfig.jwtSecretKey(propriedades(secret));

        assertEquals("HmacSHA256", chave.getAlgorithm());
        assertEquals(32, chave.getEncoded().length);
    }

    @Test
    void deveRejeitarChaveQueNaoEstaEmBase64() {
        assertThrows(
                IllegalStateException.class,
                () -> jwtConfig.jwtSecretKey(
                        propriedades("substitua-por-uma-chave-base64-de-256-bits"))
        );
    }

    @Test
    void deveRejeitarChaveComMenosDe32Bytes() {
        String secret = Base64.getEncoder().encodeToString(new byte[16]);

        assertThrows(
                IllegalStateException.class,
                () -> jwtConfig.jwtSecretKey(propriedades(secret))
        );
    }
}
