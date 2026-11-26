package com.curso.hefishing.service;

import com.curso.hefishing.domain.Fornecedor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FornecedorServiceTest {

    @Autowired
    private FornecedorService fornecedorService;

    @Test
    void deveCadastrarFornecedor() {
        Fornecedor fornecedor = new Fornecedor(
                "Fornecedor Pesca Brasil",
                "11222333000181"
        );

        Fornecedor salvo = fornecedorService.cadastrar(fornecedor);

        assertNotNull(salvo.getId());
        assertEquals("Fornecedor Pesca Brasil", salvo.getRazaoSocial());
        assertEquals("11222333000181", salvo.getCnpj());
    }

    @Test
    void deveImpedirFornecedorDuplicadoPorCnpj() {
        fornecedorService.cadastrar(
                new Fornecedor(
                        "Fornecedor Pesca Brasil",
                        "11222333000181"
                )
        );

        assertThrows(
                RecursoDuplicadoException.class,
                () -> fornecedorService.cadastrar(
                        new Fornecedor(
                                "Outro Fornecedor",
                                "11222333000181"
                        )
                )
        );
    }

    @Test
    void deveBuscarFornecedorPorId() {
        Fornecedor salvo = fornecedorService.cadastrar(
                new Fornecedor(
                        "Fornecedor Pesca Brasil",
                        "11222333000181"
                )
        );

        Fornecedor encontrado =
                fornecedorService.buscarPorId(salvo.getId());

        assertEquals(salvo.getId(), encontrado.getId());
        assertEquals("Fornecedor Pesca Brasil", encontrado.getRazaoSocial());
    }

    @Test
    void deveLancarExcecaoAoBuscarFornecedorInexistente() {
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> fornecedorService.buscarPorId(999999L)
        );
    }

    @Test
    void deveListarFornecedores() {
        fornecedorService.cadastrar(
                new Fornecedor(
                        "Fornecedor Pesca Brasil",
                        "11222333000181"
                )
        );

        fornecedorService.cadastrar(
                new Fornecedor(
                        "Fornecedor Iscas Brasil",
                        "98765432000198"
                )
        );

        assertTrue(fornecedorService.listar().size() >= 2);
    }
}