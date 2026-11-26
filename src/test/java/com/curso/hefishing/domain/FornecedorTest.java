package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FornecedorTest {

    @Test
    void deveCriarFornecedorAtivo() {
        Fornecedor fornecedor = new Fornecedor(
                "Fornecedor Pesca Brasil",
                "11222333000181"
        );

        assertEquals("Fornecedor Pesca Brasil", fornecedor.getRazaoSocial());
        assertEquals("11222333000181", fornecedor.getCnpj());
        assertEquals(Status.ATIVO, fornecedor.getStatus());
    }

    @Test
    void deveRejeitarRazaoSocialVazia() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Fornecedor("", "11222333000181")
        );
    }

    @Test
    void deveRejeitarCnpjInvalido() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Fornecedor(
                        "Fornecedor Pesca Brasil",
                        "123"
                )
        );
    }

    @Test
    void deveRejeitarCnpjComDigitoVerificadorInvalido() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Fornecedor(
                        "Fornecedor Pesca Brasil",
                        "11222333000182"
                )
        );
    }

    @Test
    void deveInativarFornecedor() {
        Fornecedor fornecedor = new Fornecedor(
                "Fornecedor Pesca Brasil",
                "11222333000181"
        );

        fornecedor.inativar();

        assertEquals(Status.INATIVO, fornecedor.getStatus());
    }

    @Test
    void deveAtivarFornecedor() {
        Fornecedor fornecedor = new Fornecedor(
                "Fornecedor Pesca Brasil",
                "11222333000181"
        );

        fornecedor.inativar();
        fornecedor.ativar();

        assertEquals(Status.ATIVO, fornecedor.getStatus());
    }
}