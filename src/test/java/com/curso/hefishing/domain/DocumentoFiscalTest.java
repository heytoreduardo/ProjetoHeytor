package com.curso.hefishing.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DocumentoFiscalTest {

    @Test
    void deveAceitarCpfValido() {
        assertTrue(DocumentoFiscal.cpfValido("52998224725"));
        assertTrue(DocumentoFiscal.cpfValido("11144477735"));
    }

    @Test
    void deveRejeitarCpfComDigitoVerificadorErrado() {
        assertFalse(DocumentoFiscal.cpfValido("52998224724"));
    }

    @Test
    void deveRejeitarCpfComFormatoInvalido() {
        assertFalse(DocumentoFiscal.cpfValido(null));
        assertFalse(DocumentoFiscal.cpfValido(""));
        assertFalse(DocumentoFiscal.cpfValido("529.982.247-25"));
        assertFalse(DocumentoFiscal.cpfValido("5299822472"));
    }

    @Test
    void deveRejeitarCpfComDigitosRepetidos() {
        assertFalse(DocumentoFiscal.cpfValido("11111111111"));
    }

    @Test
    void deveAceitarCnpjValido() {
        assertTrue(DocumentoFiscal.cnpjValido("11222333000181"));
        assertTrue(DocumentoFiscal.cnpjValido("98765432000198"));
    }

    @Test
    void deveRejeitarCnpjComDigitoVerificadorErrado() {
        assertFalse(DocumentoFiscal.cnpjValido("11222333000182"));
    }

    @Test
    void deveRejeitarCnpjComFormatoInvalido() {
        assertFalse(DocumentoFiscal.cnpjValido(null));
        assertFalse(DocumentoFiscal.cnpjValido("11.222.333/0001-81"));
        assertFalse(DocumentoFiscal.cnpjValido("1122233300018"));
    }

    @Test
    void deveRejeitarCnpjComDigitosRepetidos() {
        assertFalse(DocumentoFiscal.cnpjValido("00000000000000"));
    }
}
