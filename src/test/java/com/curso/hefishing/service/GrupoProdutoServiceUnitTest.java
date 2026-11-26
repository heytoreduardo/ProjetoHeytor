package com.curso.hefishing.service;

import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.repository.GrupoProdutoRepository;
import com.curso.hefishing.repository.ProdutoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrupoProdutoServiceUnitTest {

    @Mock
    private GrupoProdutoRepository grupoProdutoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private GrupoProdutoService grupoProdutoService;

    @Test
    void naoDeveSalvarGrupoComNomeDuplicado() {
        when(grupoProdutoRepository.existsByNomeIgnoreCase("Iscas"))
                .thenReturn(true);

        assertThrows(
                RecursoDuplicadoException.class,
                () -> grupoProdutoService.cadastrar(new GrupoProduto("Iscas"))
        );

        verify(grupoProdutoRepository, never()).save(any());
    }

    @Test
    void naoDeveExcluirGrupoQuePossuiProdutos() {
        GrupoProduto grupo = new GrupoProduto("Varas");

        when(grupoProdutoRepository.findById(1L))
                .thenReturn(Optional.of(grupo));
        when(produtoRepository.existsByGrupoId(1L)).thenReturn(true);

        assertThrows(
                RecursoEmUsoException.class,
                () -> grupoProdutoService.excluir(1L)
        );

        verify(grupoProdutoRepository, never()).delete(any(GrupoProduto.class));
    }

    @Test
    void deveInativarGrupoEncontrado() {
        GrupoProduto grupo = new GrupoProduto("Molinetes");

        when(grupoProdutoRepository.findById(1L))
                .thenReturn(Optional.of(grupo));

        grupoProdutoService.alterarStatus(1L, Status.INATIVO);

        assertEquals(Status.INATIVO, grupo.getStatus());
    }

    @Test
    void deveRejeitarOrdenacaoPorCampoNaoPermitido() {
        PageRequest pagina = PageRequest.of(0, 10, Sort.by("senha"));

        assertThrows(
                IllegalArgumentException.class,
                () -> grupoProdutoService.pesquisar(null, null, pagina)
        );
    }
}
