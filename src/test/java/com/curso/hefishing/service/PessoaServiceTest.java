package com.curso.hefishing.service;

import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PessoaServiceTest {

    @Autowired
    private PessoaService pessoaService;

    private Pessoa cadastrar(String nome, String email, String cpf) {
        return pessoaService.cadastrar(
                new Pessoa(nome, email, cpf, LocalDate.now())
        );
    }

    @Test
    void deveCadastrarPessoa() {
        Pessoa salva = cadastrar(
                "Carlos Almeida",
                "carlos@example.com",
                "52998224725"
        );

        assertNotNull(salva.getId());
        assertEquals("52998224725", salva.getCpf());
        assertEquals(Status.ATIVO, salva.getStatus());
    }

    @Test
    void deveImpedirCpfDuplicado() {
        cadastrar("Carlos Almeida", "carlos@example.com", "52998224725");

        assertThrows(
                RecursoDuplicadoException.class,
                () -> cadastrar("Outro Carlos", "outro@example.com", "52998224725")
        );
    }

    @Test
    void deveImpedirEmailDuplicadoIgnorandoMaiusculas() {
        cadastrar("Carlos Almeida", "carlos@example.com", "52998224725");

        assertThrows(
                RecursoDuplicadoException.class,
                () -> cadastrar("Bruno Lima", "CARLOS@example.com", "11144477735")
        );
    }

    @Test
    void deveBuscarPessoaPorId() {
        Pessoa salva = cadastrar(
                "Carlos Almeida",
                "carlos@example.com",
                "52998224725"
        );

        assertEquals(
                "Carlos Almeida",
                pessoaService.buscarPorId(salva.getId()).getNome()
        );
    }

    @Test
    void deveLancarExcecaoAoBuscarPessoaInexistente() {
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> pessoaService.buscarPorId(999999L)
        );
    }

    @Test
    void devePermitirAlterarMantendoOProprioCpf() {
        Pessoa salva = cadastrar(
                "Carlos Almeida",
                "carlos@example.com",
                "52998224725"
        );

        Pessoa alterada = pessoaService.alterar(
                salva.getId(),
                "Carlos Eduardo Almeida",
                "carlos@example.com",
                "52998224725"
        );

        assertEquals("Carlos Eduardo Almeida", alterada.getNome());
    }

    @Test
    void deveImpedirAlterarParaCpfDeOutraPessoa() {
        cadastrar("Carlos Almeida", "carlos@example.com", "52998224725");
        Pessoa bruno = cadastrar("Bruno Lima", "bruno@example.com", "11144477735");

        assertThrows(
                RecursoDuplicadoException.class,
                () -> pessoaService.alterar(
                        bruno.getId(),
                        "Bruno Lima",
                        "bruno@example.com",
                        "52998224725"
                )
        );
    }

    @Test
    void deveInativarPessoa() {
        Pessoa salva = cadastrar(
                "Carlos Almeida",
                "carlos@example.com",
                "52998224725"
        );

        Pessoa inativa = pessoaService.alterarStatus(salva.getId(), Status.INATIVO);

        assertEquals(Status.INATIVO, inativa.getStatus());
    }

    @Test
    void devePesquisarPorNomeEStatus() {
        cadastrar("Carlos Almeida", "carlos@example.com", "52998224725");
        Pessoa bruno = cadastrar("Bruno Lima", "bruno@example.com", "11144477735");
        pessoaService.alterarStatus(bruno.getId(), Status.INATIVO);

        Page<Pessoa> pagina = pessoaService.pesquisar(
                "lima",
                null,
                Status.INATIVO,
                PageRequest.of(0, 10, Sort.by("nome"))
        );

        assertEquals(1, pagina.getTotalElements());
        assertEquals("Bruno Lima", pagina.getContent().get(0).getNome());
    }

    @Test
    void deveRejeitarOrdenacaoInvalida() {
        assertThrows(
                IllegalArgumentException.class,
                () -> pessoaService.pesquisar(
                        null,
                        null,
                        null,
                        PageRequest.of(0, 10, Sort.by("senha"))
                )
        );
    }
}
