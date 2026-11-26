package com.curso.hefishing.service;

import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.repository.PessoaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMINISTRADOR")
class AutenticacaoServiceTest {

    private static final String SENHA = "isca-viva-no-rio-2026";
    private static final String ORIGEM = "127.0.0.1";

    @Autowired
    private AutenticacaoService autenticacaoService;

    @Autowired
    private ContaAcessoService contaAcessoService;

    @Autowired
    private PessoaRepository pessoaRepository;

    private void criarConta(String login) {
        Pessoa pessoa = pessoaRepository.save(
                new Pessoa("Heytor Eduardo", login + "@example.com",
                        "52998224725", LocalDate.now())
        );

        contaAcessoService.cadastrar(pessoa.getId(), login, SENHA, "administrador");
    }

    @Test
    void deveEmitirTokenComValidadeDe30Minutos() {
        criarConta("heytor");

        TokensAutenticacao tokens = autenticacaoService.autenticar("heytor", SENHA, ORIGEM);

        assertFalse(tokens.acesso().valor().isBlank());
        assertEquals(1800, tokens.acesso().duracaoSegundos());
        assertTrue(tokens.acesso().expiraEm().isAfter(Instant.now()));
        assertFalse(tokens.refreshToken().isBlank());
        assertTrue(tokens.refreshTokenExpiraEm().isAfter(tokens.acesso().expiraEm()));
    }

    @Test
    void deveRejeitarSenhaIncorreta() {
        criarConta("heytor");

        CredenciaisInvalidasException ex = assertThrows(
                CredenciaisInvalidasException.class,
                () -> autenticacaoService.autenticar("heytor", "senha-errada-2026", ORIGEM)
        );

        assertEquals("Login ou senha inválidos", ex.getMessage());
    }

    @Test
    void deveRejeitarLoginInexistenteComMesmaMensagem() {
        CredenciaisInvalidasException ex = assertThrows(
                CredenciaisInvalidasException.class,
                () -> autenticacaoService.autenticar("ninguem", SENHA, ORIGEM)
        );

        assertEquals("Login ou senha inválidos", ex.getMessage());
    }
}
