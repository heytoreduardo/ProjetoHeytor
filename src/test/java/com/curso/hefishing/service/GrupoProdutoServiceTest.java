package com.curso.hefishing.service;

import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Produto;
import com.curso.hefishing.domain.Status;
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
class GrupoProdutoServiceTest {

    @Autowired
    private GrupoProdutoService grupoProdutoService;

    @Autowired
    private ProdutoService produtoService;

    @Test
    void deveCadastrarGrupoProduto() {
        GrupoProduto grupo = new GrupoProduto("Iscas");

        GrupoProduto salvo = grupoProdutoService.cadastrar(grupo);

        assertNotNull(salvo.getId());
        assertEquals("Iscas", salvo.getNome());
        assertEquals(Status.ATIVO, salvo.getStatus());
    }

    @Test
    void deveImpedirGrupoProdutoDuplicadoPorNome() {
        grupoProdutoService.cadastrar(new GrupoProduto("Iscas"));

        assertThrows(
                RecursoDuplicadoException.class,
                () -> grupoProdutoService.cadastrar(new GrupoProduto("iscas"))
        );
    }

    @Test
    void deveBuscarGrupoProdutoPorId() {
        GrupoProduto salvo =
                grupoProdutoService.cadastrar(new GrupoProduto("Varas"));

        GrupoProduto encontrado =
                grupoProdutoService.buscarPorId(salvo.getId());

        assertEquals(salvo.getId(), encontrado.getId());
        assertEquals("Varas", encontrado.getNome());
    }

    @Test
    void deveLancarExcecaoAoBuscarGrupoInexistente() {
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> grupoProdutoService.buscarPorId(999999L)
        );
    }

    @Test
    void deveListarGruposProduto() {
        grupoProdutoService.cadastrar(new GrupoProduto("Anzóis"));
        grupoProdutoService.cadastrar(new GrupoProduto("Linhas"));

        Page<GrupoProduto> pagina = grupoProdutoService.pesquisar(
                null,
                null,
                PageRequest.of(0, 100)
        );

        assertTrue(pagina.getTotalElements() >= 2);
    }

    @Test
    void deveAlterarNomeDoGrupo() {
        GrupoProduto salvo =
                grupoProdutoService.cadastrar(new GrupoProduto("Carretilhas"));

        GrupoProduto alterado =
                grupoProdutoService.alterar(salvo.getId(), "  Molinetes  ");

        assertEquals("Molinetes", alterado.getNome());
    }

    @Test
    void devePermitirAlterarGrupoMantendoOMesmoNome() {
        GrupoProduto salvo =
                grupoProdutoService.cadastrar(new GrupoProduto("Carretilhas"));

        GrupoProduto alterado =
                grupoProdutoService.alterar(salvo.getId(), "CARRETILHAS");

        assertEquals("CARRETILHAS", alterado.getNome());
    }

    @Test
    void deveImpedirAlterarNomeParaNomeDeOutroGrupo() {
        grupoProdutoService.cadastrar(new GrupoProduto("Iscas"));
        GrupoProduto outro =
                grupoProdutoService.cadastrar(new GrupoProduto("Varas"));

        assertThrows(
                RecursoDuplicadoException.class,
                () -> grupoProdutoService.alterar(outro.getId(), "iscas")
        );
    }

    @Test
    void deveInativarEAtivarGrupo() {
        GrupoProduto salvo =
                grupoProdutoService.cadastrar(new GrupoProduto("Linhas"));

        assertEquals(
                Status.INATIVO,
                grupoProdutoService.alterarStatus(salvo.getId(), Status.INATIVO)
                        .getStatus()
        );
        assertEquals(
                Status.ATIVO,
                grupoProdutoService.alterarStatus(salvo.getId(), Status.ATIVO)
                        .getStatus()
        );
    }

    @Test
    void deveExcluirGrupoSemProdutos() {
        GrupoProduto salvo =
                grupoProdutoService.cadastrar(new GrupoProduto("Boias"));

        grupoProdutoService.excluir(salvo.getId());

        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> grupoProdutoService.buscarPorId(salvo.getId())
        );
    }

    @Test
    void naoDeveExcluirGrupoComProdutos() {
        GrupoProduto grupo =
                grupoProdutoService.cadastrar(new GrupoProduto("Iscas"));
        produtoService.cadastrar(
                new Produto(
                        "7893333333333",
                        "Isca de silicone",
                        new BigDecimal("10.000"),
                        new BigDecimal("12.90"),
                        LocalDate.now()
                ),
                grupo.getId(),
                null
        );

        assertThrows(
                RecursoEmUsoException.class,
                () -> grupoProdutoService.excluir(grupo.getId())
        );
    }

    @Test
    void devePesquisarGruposPorNomeEStatus() {
        grupoProdutoService.cadastrar(new GrupoProduto("Anzóis de Aço"));
        GrupoProduto inativo =
                grupoProdutoService.cadastrar(new GrupoProduto("Anzóis Pequenos"));
        grupoProdutoService.alterarStatus(inativo.getId(), Status.INATIVO);
        grupoProdutoService.cadastrar(new GrupoProduto("Chumbadas"));

        Page<GrupoProduto> porNome = grupoProdutoService.pesquisar(
                "ANZÓIS",
                null,
                PageRequest.of(0, 10)
        );
        Page<GrupoProduto> porNomeEStatus = grupoProdutoService.pesquisar(
                "anzóis",
                Status.INATIVO,
                PageRequest.of(0, 10)
        );

        assertEquals(2, porNome.getTotalElements());
        assertEquals(1, porNomeEStatus.getTotalElements());
        assertEquals("Anzóis Pequenos", porNomeEStatus.getContent().get(0).getNome());
    }

    @Test
    void deveRejeitarOrdenacaoPorCampoNaoPermitido() {
        assertThrows(
                IllegalArgumentException.class,
                () -> grupoProdutoService.pesquisar(
                        null,
                        null,
                        PageRequest.of(0, 10, Sort.by("produtos"))
                )
        );
    }
}
