package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ContaAcessoTest {

    private Pessoa criarPessoa() {
        return new Pessoa(
                "Heytor Eduardo",
                "heytor@example.com",
                "52998224725",
                LocalDate.now()
        );
    }

    private ContaAcesso criarConta(Pessoa pessoa) {
        return new ContaAcesso(pessoa, " Heytor.Eduardo ", "{bcrypt}hash");
    }

    @Test
    void deveCriarContaAtivaComPerfilOperadorELoginNormalizado() {
        ContaAcesso conta = criarConta(criarPessoa());

        assertEquals("heytor.eduardo", conta.getLogin());
        assertEquals(StatusContaAcesso.ATIVA, conta.getStatus());
        assertEquals(Set.of(PerfilAcesso.OPERADOR), conta.getPerfis());
    }

    @Test
    void devePermitirAutenticacaoSomenteComContaEPessoaAtivas() {
        Pessoa pessoa = criarPessoa();
        ContaAcesso conta = criarConta(pessoa);

        assertTrue(conta.podeAutenticar());

        conta.bloquear();
        assertFalse(conta.podeAutenticar());

        conta.ativar();
        assertTrue(conta.podeAutenticar());

        pessoa.inativar();
        assertFalse(conta.podeAutenticar());
    }

    @ParameterizedTest(name = "login inválido: [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void deveRejeitarLoginNuloOuEmBranco(String loginInvalido) {
        Pessoa pessoa = criarPessoa();

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> new ContaAcesso(pessoa, loginInvalido, "{bcrypt}hash")
        );

        assertEquals("Login é obrigatório", erro.getMessage());
    }

    @Test
    void deveRejeitarHashVazio() {
        Pessoa pessoa = criarPessoa();

        assertThrows(
                IllegalArgumentException.class,
                () -> new ContaAcesso(pessoa, "heytor", " ")
        );
    }

    @Test
    void deveAlterarSenhaSomenteQuandoOHashForValido() {
        ContaAcesso conta = criarConta(criarPessoa());

        conta.alterarSenha("  {bcrypt}novo-hash  ");

        assertEquals("{bcrypt}novo-hash", conta.getSenhaHash());
        assertThrows(
                IllegalArgumentException.class,
                () -> conta.alterarSenha(" ")
        );
    }

    @Test
    void deveAdministrarPerfisSemPermitirContaSemPerfil() {
        ContaAcesso conta = criarConta(criarPessoa());

        conta.concederPerfil(PerfilAcesso.ADMINISTRADOR);
        conta.substituirPerfis(Set.of(PerfilAcesso.ADMINISTRADOR));

        assertTrue(conta.possuiPerfil(PerfilAcesso.ADMINISTRADOR));
        assertFalse(conta.possuiPerfil(PerfilAcesso.OPERADOR));
        assertThrows(
                IllegalArgumentException.class,
                () -> conta.substituirPerfis(Set.of())
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> conta.substituirPerfis(null)
        );
        assertThrows(
                NullPointerException.class,
                () -> conta.concederPerfil(null)
        );
    }

    @Test
    void deveRejeitarPessoaNula() {
        assertThrows(
                NullPointerException.class,
                () -> new ContaAcesso(null, "heytor", "{bcrypt}hash")
        );
    }
}
