package com.curso.hefishing.service;

import com.curso.hefishing.domain.Cliente;
import com.curso.hefishing.domain.Colaborador;
import com.curso.hefishing.domain.FuncaoColaborador;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClienteServiceTest {

    @Autowired
    private PessoaService pessoaService;

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private ColaboradorService colaboradorService;

    private Pessoa pessoa;

    @BeforeEach
    void setUp() {
        pessoa = pessoaService.cadastrar(
                new Pessoa(
                        "Carlos Almeida",
                        "carlos@example.com",
                        "52998224725",
                        LocalDate.now()
                )
        );
    }

    @Test
    void deveCadastrarClienteParaPessoa() {
        Cliente cliente = clienteService.cadastrar(pessoa.getId(), "(51) 99999-0000");

        assertNotNull(cliente.getId());
        assertEquals(pessoa.getId(), cliente.getPessoa().getId());
        assertEquals("(51) 99999-0000", cliente.getTelefone());
    }

    @Test
    void deveImpedirSegundoCadastroDeClienteParaMesmaPessoa() {
        clienteService.cadastrar(pessoa.getId(), null);

        assertThrows(
                RecursoDuplicadoException.class,
                () -> clienteService.cadastrar(pessoa.getId(), null)
        );
    }

    @Test
    void deveImpedirClienteParaPessoaInativa() {
        pessoaService.alterarStatus(pessoa.getId(), Status.INATIVO);

        assertThrows(
                IllegalArgumentException.class,
                () -> clienteService.cadastrar(pessoa.getId(), null)
        );
    }

    @Test
    void deveImpedirClienteParaPessoaInexistente() {
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> clienteService.cadastrar(999999L, null)
        );
    }

    @Test
    void devePermitirMesmaPessoaComoClienteEColaborador() {
        Cliente cliente = clienteService.cadastrar(pessoa.getId(), null);

        Colaborador colaborador = colaboradorService.cadastrar(
                pessoa.getId(),
                "VEN-001",
                FuncaoColaborador.VENDEDOR,
                LocalDate.now()
        );

        assertEquals(
                cliente.getPessoa().getId(),
                colaborador.getPessoa().getId()
        );
    }

    @Test
    void deveImpedirMatriculaDuplicada() {
        Pessoa bruno = pessoaService.cadastrar(
                new Pessoa(
                        "Bruno Lima",
                        "bruno@example.com",
                        "11144477735",
                        LocalDate.now()
                )
        );

        colaboradorService.cadastrar(
                pessoa.getId(),
                "VEN-001",
                FuncaoColaborador.VENDEDOR,
                LocalDate.now()
        );

        assertThrows(
                RecursoDuplicadoException.class,
                () -> colaboradorService.cadastrar(
                        bruno.getId(),
                        "VEN-001",
                        FuncaoColaborador.GERENTE,
                        LocalDate.now()
                )
        );
    }

    @Test
    void deveAlterarTelefoneDoCliente() {
        Cliente cliente = clienteService.cadastrar(pessoa.getId(), null);

        Cliente alterado = clienteService.alterar(cliente.getId(), "(51) 98888-1111");

        assertEquals("(51) 98888-1111", alterado.getTelefone());
    }
}
