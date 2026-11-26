package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SessaoRefreshTokenTest {

    private static final Instant CRIACAO = Instant.parse("2026-11-26T12:00:00Z");

    private ContaAcesso criarConta() {
        Pessoa pessoa = new Pessoa(
                "Heytor Eduardo",
                "heytor@example.com",
                "52998224725",
                LocalDate.of(2026, 11, 26)
        );

        return new ContaAcesso(pessoa, "heytor", "{bcrypt}hash");
    }

    private SessaoRefreshToken criarSessao(Instant expiraEm) {
        return new SessaoRefreshToken(
                criarConta(),
                "familia-1",
                "a".repeat(64),
                CRIACAO,
                CRIACAO,
                expiraEm
        );
    }

    @Test
    void deveCriarSessaoSemUsoNemRevogacao() {
        SessaoRefreshToken sessao = criarSessao(CRIACAO.plus(Duration.ofHours(8)));

        assertEquals("familia-1", sessao.getFamiliaId());
        assertFalse(sessao.foiUtilizada());
        assertFalse(sessao.foiRevogada());
        assertNull(sessao.getMotivoRevogacao());
    }

    @Test
    void naoDeveCriarSessaoQueExpiraAntesOuNaCriacao() {
        assertThrows(
                IllegalArgumentException.class,
                () -> criarSessao(CRIACAO)
        );
    }

    @Test
    void naoDeveCriarSessaoSemHashOuFamilia() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new SessaoRefreshToken(
                        criarConta(), " ", "a".repeat(64),
                        CRIACAO, CRIACAO, CRIACAO.plusSeconds(1))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new SessaoRefreshToken(
                        criarConta(), "familia-1", null,
                        CRIACAO, CRIACAO, CRIACAO.plusSeconds(1))
        );
    }

    @Test
    void deveExpirarPorInatividadeAoAtingirOLimite() {
        SessaoRefreshToken sessao = criarSessao(CRIACAO.plus(Duration.ofHours(8)));
        Duration limite = Duration.ofMinutes(30);

        assertFalse(sessao.expirouPorInatividade(
                CRIACAO.plus(Duration.ofMinutes(29)), limite));
        assertTrue(sessao.expirouPorInatividade(
                CRIACAO.plus(Duration.ofMinutes(30)), limite));
    }

    @Test
    void deveExpirarAbsolutamenteAoAtingirOLimite() {
        Instant limite = CRIACAO.plus(Duration.ofHours(8));
        SessaoRefreshToken sessao = criarSessao(limite);

        assertFalse(sessao.expirouAbsolutamente(limite.minusSeconds(1)));
        assertTrue(sessao.expirouAbsolutamente(limite));
    }

    @Test
    void deveMarcarComoUtilizadaUmaUnicaVez() {
        SessaoRefreshToken sessao = criarSessao(CRIACAO.plus(Duration.ofHours(8)));

        sessao.marcarUtilizada(CRIACAO.plusSeconds(60));

        assertTrue(sessao.foiUtilizada());
        assertEquals(CRIACAO.plusSeconds(60), sessao.getUtilizadaEm());
        assertThrows(
                IllegalStateException.class,
                () -> sessao.marcarUtilizada(CRIACAO.plusSeconds(120))
        );
    }

    @Test
    void deveRevogarPreservandoAPrimeiraRevogacao() {
        SessaoRefreshToken sessao = criarSessao(CRIACAO.plus(Duration.ofHours(8)));

        sessao.revogar(CRIACAO.plusSeconds(60), MotivoRevogacaoRefreshToken.LOGOUT);
        sessao.revogar(CRIACAO.plusSeconds(120), MotivoRevogacaoRefreshToken.REUTILIZACAO);

        assertTrue(sessao.foiRevogada());
        assertEquals(CRIACAO.plusSeconds(60), sessao.getRevogadaEm());
        assertEquals(MotivoRevogacaoRefreshToken.LOGOUT, sessao.getMotivoRevogacao());
    }
}
