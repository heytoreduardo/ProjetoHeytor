package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ColaboradorTest {

    private Colaborador criarColaborador(FuncaoColaborador funcao) {
        Pessoa pessoa = new Pessoa(
                "Bruno Lima",
                "bruno@example.com",
                "11144477735",
                LocalDate.now()
        );

        return new Colaborador(pessoa, "COL-001", funcao, LocalDate.now());
    }

    @Test
    void devePermitirVendaParaVendedorEGerente() {
        assertTrue(criarColaborador(FuncaoColaborador.VENDEDOR).podeVender());
        assertTrue(criarColaborador(FuncaoColaborador.GERENTE).podeVender());
    }

    @Test
    void deveImpedirVendaParaEstoquistaEAdministrativo() {
        assertFalse(criarColaborador(FuncaoColaborador.ESTOQUISTA).podeVender());
        assertFalse(criarColaborador(FuncaoColaborador.ADMINISTRATIVO).podeVender());
    }

    @Test
    void deveRejeitarMatriculaVazia() {
        Pessoa pessoa = new Pessoa(
                "Bruno Lima",
                "bruno@example.com",
                "11144477735",
                LocalDate.now()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Colaborador(
                        pessoa,
                        " ",
                        FuncaoColaborador.VENDEDOR,
                        LocalDate.now()
                )
        );
    }

    @Test
    void deveAlterarMatriculaEFuncao() {
        Colaborador colaborador = criarColaborador(FuncaoColaborador.VENDEDOR);

        colaborador.alterarDados("COL-002", FuncaoColaborador.GERENTE);

        assertEquals("COL-002", colaborador.getMatricula());
        assertEquals(FuncaoColaborador.GERENTE, colaborador.getFuncao());
    }
}
