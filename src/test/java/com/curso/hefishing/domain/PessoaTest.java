package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PessoaTest {

    private Pessoa criarPessoa() {
        return new Pessoa(
                "Carlos Almeida",
                "Carlos@Example.com",
                "52998224725",
                LocalDate.now()
        );
    }

    @Test
    void deveCriarPessoaAtivaComEmailNormalizado() {
        Pessoa pessoa = criarPessoa();

        assertEquals("Carlos Almeida", pessoa.getNome());
        assertEquals("carlos@example.com", pessoa.getEmail());
        assertEquals("52998224725", pessoa.getCpf());
        assertEquals(Status.ATIVO, pessoa.getStatus());
    }

    @Test
    void deveRejeitarCpfInvalido() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Pessoa(
                        "Carlos Almeida",
                        "carlos@example.com",
                        "52998224724",
                        LocalDate.now()
                )
        );
    }

    @Test
    void deveRejeitarNomeVazio() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Pessoa(
                        " ",
                        "carlos@example.com",
                        "52998224725",
                        LocalDate.now()
                )
        );
    }

    @Test
    void deveRejeitarEmailInvalido() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Pessoa(
                        "Carlos Almeida",
                        "carlos",
                        "52998224725",
                        LocalDate.now()
                )
        );
    }

    @Test
    void deveAlterarDados() {
        Pessoa pessoa = criarPessoa();

        pessoa.alterarDados(
                "Carlos Eduardo Almeida",
                "carlos.eduardo@example.com",
                "11144477735"
        );

        assertEquals("Carlos Eduardo Almeida", pessoa.getNome());
        assertEquals("carlos.eduardo@example.com", pessoa.getEmail());
        assertEquals("11144477735", pessoa.getCpf());
    }

    @Test
    void deveInativarEAtivarPessoa() {
        Pessoa pessoa = criarPessoa();

        pessoa.inativar();
        assertEquals(Status.INATIVO, pessoa.getStatus());

        pessoa.ativar();
        assertEquals(Status.ATIVO, pessoa.getStatus());
    }
}
