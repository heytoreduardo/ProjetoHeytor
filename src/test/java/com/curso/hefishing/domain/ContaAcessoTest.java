package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;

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

    @Test
    void deveRejeitarLoginEHashVazios() {
        Pessoa pessoa = criarPessoa();

        assertThrows(
                IllegalArgumentException.class,
                () -> new ContaAcesso(pessoa, " ", "{bcrypt}hash")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new ContaAcesso(pessoa, "heytor", " ")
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
