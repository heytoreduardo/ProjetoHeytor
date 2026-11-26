package com.curso.hefishing.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class VendaTest {

    private Venda venda;
    private Produto molinete;
    private Produto isca;

    private Produto criarProduto(String codigoBarras, String descricao, String valor) {
        return new Produto(
                codigoBarras,
                descricao,
                new BigDecimal("10.000"),
                new BigDecimal(valor),
                LocalDate.now()
        );
    }

    @BeforeEach
    void setUp() {
        Pessoa pessoaCliente = new Pessoa(
                "Carlos Almeida",
                "carlos@example.com",
                "52998224725",
                LocalDate.now()
        );

        Pessoa pessoaVendedor = new Pessoa(
                "Bruno Lima",
                "bruno@example.com",
                "11144477735",
                LocalDate.now()
        );

        Cliente cliente = new Cliente(pessoaCliente, "(51) 99999-0000");

        Colaborador vendedor = new Colaborador(
                pessoaVendedor,
                "VEN-001",
                FuncaoColaborador.VENDEDOR,
                LocalDate.now()
        );

        venda = new Venda(cliente, vendedor, LocalDateTime.now());
        molinete = criarProduto("7890000000001", "Molinete 3000", "259.90");
        isca = criarProduto("7890000000002", "Isca de superfície", "39.90");
    }

    @Test
    void deveAbrirVendaSemItens() {
        assertEquals(StatusVenda.ABERTA, venda.getStatus());
        assertTrue(venda.getItens().isEmpty());
        assertEquals(new BigDecimal("0.00"), venda.calcularTotal());
    }

    @Test
    void deveCalcularTotalDosItens() {
        venda.adicionarItem(molinete, new BigDecimal("2.000"));
        venda.adicionarItem(isca, new BigDecimal("3.000"));

        assertEquals(new BigDecimal("639.50"), venda.calcularTotal());
    }

    @Test
    void devePreservarPrecoHistoricoDoItem() {
        venda.adicionarItem(molinete, new BigDecimal("2.000"));

        molinete.alterarValorUnitario(new BigDecimal("299.90"));

        assertEquals(new BigDecimal("259.90"), venda.getItens().get(0).getValorUnitario());
        assertEquals(new BigDecimal("519.80"), venda.calcularTotal());
    }

    @Test
    void deveRejeitarProdutoRepetido() {
        venda.adicionarItem(molinete, new BigDecimal("1.000"));

        assertThrows(
                IllegalArgumentException.class,
                () -> venda.adicionarItem(molinete, new BigDecimal("2.000"))
        );
    }

    @Test
    void deveRejeitarQuantidadeNaoPositiva() {
        assertThrows(
                IllegalArgumentException.class,
                () -> venda.adicionarItem(molinete, BigDecimal.ZERO)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> venda.adicionarItem(molinete, new BigDecimal("-1.000"))
        );
    }

    @Test
    void deveRejeitarRemocaoDeItemInexistente() {
        assertThrows(
                IllegalArgumentException.class,
                () -> venda.removerItem(99L)
        );
    }

    @Test
    void deveRejeitarFinalizacaoDeVendaVazia() {
        assertThrows(IllegalArgumentException.class, () -> venda.finalizar());
    }

    @Test
    void deveFinalizarVendaComItens() {
        venda.adicionarItem(molinete, new BigDecimal("1.000"));

        venda.finalizar();

        assertEquals(StatusVenda.FINALIZADA, venda.getStatus());
    }

    @Test
    void deveRejeitarAlteracoesDepoisDeFinalizada() {
        venda.adicionarItem(molinete, new BigDecimal("1.000"));
        venda.finalizar();

        assertThrows(
                IllegalStateException.class,
                () -> venda.adicionarItem(isca, new BigDecimal("1.000"))
        );
        assertThrows(IllegalStateException.class, () -> venda.removerItem(1L));
        assertThrows(IllegalStateException.class, () -> venda.finalizar());
        assertThrows(IllegalStateException.class, () -> venda.cancelar());
    }

    @Test
    void deveCancelarVendaAberta() {
        venda.cancelar();

        assertEquals(StatusVenda.CANCELADA, venda.getStatus());
        assertThrows(
                IllegalStateException.class,
                () -> venda.adicionarItem(molinete, new BigDecimal("1.000"))
        );
    }
}
