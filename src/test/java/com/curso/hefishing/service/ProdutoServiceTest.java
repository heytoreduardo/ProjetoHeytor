package com.curso.hefishing.service;

import com.curso.hefishing.domain.Fornecedor;
import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.repository.FornecedorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProdutoServiceTest {

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private GrupoProdutoService grupoProdutoService;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    private Produto cadastrar(
            String codigoBarras,
            String descricao,
            String saldo,
            String estoqueMinimo,
            GrupoProduto grupo,
            Long fornecedorId) {
        return produtoService.cadastrar(
                new Produto(
                        codigoBarras,
                        descricao,
                        new BigDecimal(saldo),
                        new BigDecimal("49.90"),
                        new BigDecimal(estoqueMinimo),
                        LocalDate.now()
                ),
                grupo.getId(),
                fornecedorId
        );
    }

    @Test
    void deveCadastrarProdutoComGrupo() {
        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Iscas")
        );

        Produto produto = new Produto(
                "7891234567890",
                "Isca artificial",
                new BigDecimal("10.000"),
                new BigDecimal("39.90"),
                LocalDate.now()
        );

        Produto salvo = produtoService.cadastrar(
                produto,
                grupo.getId(),
                null
        );

        assertNotNull(salvo.getId());
        assertEquals("7891234567890", salvo.getCodigoBarras());
        assertEquals(grupo.getId(), salvo.getGrupo().getId());
    }

    @Test
    void deveImpedirProdutoDuplicadoPorCodigoBarras() {
        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Varas")
        );

        Produto primeiro = new Produto(
                "7891111111111",
                "Vara de pesca",
                new BigDecimal("5.000"),
                new BigDecimal("199.90"),
                LocalDate.now()
        );

        produtoService.cadastrar(
                primeiro,
                grupo.getId(),
                null
        );

        Produto segundo = new Produto(
                "7891111111111",
                "Outra vara",
                new BigDecimal("2.000"),
                new BigDecimal("299.90"),
                LocalDate.now()
        );

        assertThrows(
                RecursoDuplicadoException.class,
                () -> produtoService.cadastrar(
                        segundo,
                        grupo.getId(),
                        null
                )
        );
    }

    @Test
    void deveLancarExcecaoQuandoGrupoNaoExiste() {
        Produto produto = new Produto(
                "7892222222222",
                "Linha de pesca",
                new BigDecimal("20.000"),
                new BigDecimal("49.90"),
                LocalDate.now()
        );

        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> produtoService.cadastrar(
                        produto,
                        999999L,
                        null
                )
        );
    }

    @Test
    void deveAlterarProdutoTrocandoDeGrupoEFornecedor() {
        GrupoProduto varas = grupoProdutoService.cadastrar(
                new GrupoProduto("Varas")
        );
        GrupoProduto molinetes = grupoProdutoService.cadastrar(
                new GrupoProduto("Molinetes")
        );
        Fornecedor fornecedor = fornecedorRepository.save(
                new Fornecedor("Pesca Forte Ltda", "11222333000181")
        );
        Produto produto = cadastrar(
                "7894444444444", "Vara telescópica", "10.000", "2.000", varas, null
        );

        Produto alterado = produtoService.alterar(
                produto.getId(),
                "Molinete 3000",
                new BigDecimal("259.90"),
                new BigDecimal("4.000"),
                molinetes.getId(),
                fornecedor.getId()
        );

        assertEquals("Molinete 3000", alterado.getDescricao());
        assertEquals(new BigDecimal("259.90"), alterado.getValorUnitario());
        assertEquals(new BigDecimal("4.000"), alterado.getEstoqueMinimo());
        assertEquals(new BigDecimal("10.000"), alterado.getSaldoEstoque());
        assertEquals("7894444444444", alterado.getCodigoBarras());
        assertSame(molinetes, alterado.getGrupo());
        assertSame(fornecedor, alterado.getFornecedor());
    }

    @Test
    void deveLancarExcecaoAoAlterarProdutoInexistente() {
        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Varas")
        );

        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> produtoService.alterar(
                        999999L,
                        "Vara",
                        new BigDecimal("10.00"),
                        BigDecimal.ZERO,
                        grupo.getId(),
                        null
                )
        );
    }

    @Test
    void deveInativarProduto() {
        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Linhas")
        );
        Produto produto = cadastrar(
                "7895555555555", "Linha 0.30mm", "10.000", "1.000", grupo, null
        );

        Produto inativo =
                produtoService.alterarStatus(produto.getId(), Status.INATIVO);

        assertEquals(Status.INATIVO, inativo.getStatus());
    }

    @Test
    void deveRegistrarEntradaESaidaDeEstoque() {
        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Iscas")
        );
        Produto produto = cadastrar(
                "7896666666666", "Isca de silicone", "10.000", "1.000", grupo, null
        );

        produtoService.receberEstoque(produto.getId(), new BigDecimal("5.000"));
        Produto atualizado =
                produtoService.retirarEstoque(produto.getId(), new BigDecimal("2.500"));

        assertEquals(new BigDecimal("12.500"), atualizado.getSaldoEstoque());
    }

    @Test
    void naoDeveRetirarMaisEstoqueDoQueOSaldo() {
        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Iscas")
        );
        Produto produto = cadastrar(
                "7897777777777", "Isca de silicone", "10.000", "1.000", grupo, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> produtoService.retirarEstoque(
                        produto.getId(),
                        new BigDecimal("10.001")
                )
        );
        assertEquals(
                new BigDecimal("10.000"),
                produtoService.buscarPorId(produto.getId()).getSaldoEstoque()
        );
    }

    @Test
    void deveExcluirProduto() {
        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Boias")
        );
        Produto produto = cadastrar(
                "7898000000001", "Boia luminosa", "10.000", "1.000", grupo, null
        );

        produtoService.excluir(produto.getId());

        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> produtoService.buscarPorId(produto.getId())
        );
    }

    @Test
    void devePesquisarProdutosComFiltrosCombinados() {
        GrupoProduto varas = grupoProdutoService.cadastrar(
                new GrupoProduto("Varas")
        );
        GrupoProduto iscas = grupoProdutoService.cadastrar(
                new GrupoProduto("Iscas")
        );
        Produto baixo = cadastrar(
                "7898000000010", "Vara de bambu", "1.000", "3.000", varas, null
        );
        cadastrar("7898000000011", "Vara de fibra", "10.000", "3.000", varas, null);
        cadastrar("7898000000012", "Isca de bambu", "1.000", "3.000", iscas, null);
        Produto inativo = cadastrar(
                "7898000000013", "Vara de carbono", "1.000", "3.000", varas, null
        );
        produtoService.alterarStatus(inativo.getId(), Status.INATIVO);

        Page<Produto> pagina = produtoService.pesquisar(
                "VARA",
                Status.ATIVO,
                varas.getId(),
                null,
                true,
                PageRequest.of(0, 10, Sort.by("descricao"))
        );
        Page<Produto> todosDoGrupo = produtoService.pesquisar(
                null,
                null,
                varas.getId(),
                null,
                null,
                PageRequest.of(0, 2, Sort.by("descricao"))
        );

        assertEquals(1, pagina.getTotalElements());
        assertEquals(baixo.getId(), pagina.getContent().get(0).getId());
        assertEquals(3, todosDoGrupo.getTotalElements());
        assertEquals(2, todosDoGrupo.getTotalPages());
        assertEquals(2, todosDoGrupo.getContent().size());
    }

    @Test
    void devePesquisarProdutosPorFornecedor() {
        GrupoProduto grupo = grupoProdutoService.cadastrar(
                new GrupoProduto("Varas")
        );
        Fornecedor fornecedor = fornecedorRepository.save(
                new Fornecedor("Pesca Forte Ltda", "11222333000181")
        );
        Produto doFornecedor = cadastrar(
                "7898000000020", "Vara de bambu", "5.000", "1.000", grupo, fornecedor.getId()
        );
        cadastrar("7898000000021", "Vara de fibra", "5.000", "1.000", grupo, null);

        Page<Produto> pagina = produtoService.pesquisar(
                null,
                null,
                null,
                fornecedor.getId(),
                null,
                PageRequest.of(0, 10)
        );

        assertEquals(1, pagina.getTotalElements());
        assertEquals(doFornecedor.getId(), pagina.getContent().get(0).getId());
    }

    @Test
    void deveRejeitarOrdenacaoPorCampoNaoPermitido() {
        assertThrows(
                IllegalArgumentException.class,
                () -> produtoService.pesquisar(
                        null,
                        null,
                        null,
                        null,
                        null,
                        PageRequest.of(0, 10, Sort.by("grupo.nome"))
                )
        );
    }
}
