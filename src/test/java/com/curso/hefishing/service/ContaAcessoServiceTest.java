package com.curso.hefishing.service;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.PerfilAcesso;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.StatusContaAcesso;
import com.curso.hefishing.repository.PessoaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "administrador", roles = "ADMINISTRADOR")
class ContaAcessoServiceTest {

    private static final String SENHA = "isca-viva-no-rio-2026";

    @Autowired
    private ContaAcessoService contaAcessoService;

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Pessoa criarPessoa(String email, String cpf) {
        return pessoaRepository.save(
                new Pessoa("Heytor Eduardo", email, cpf, LocalDate.now())
        );
    }

    @Test
    void deveCadastrarContaGuardandoApenasHashBcrypt() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");

        ContaAcesso conta = contaAcessoService.cadastrar(
                pessoa.getId(),
                "Heytor.Eduardo",
                SENHA,
                "administrador"
        );

        assertNotNull(conta.getId());
        assertEquals("heytor.eduardo", conta.getLogin());
        assertNotEquals(SENHA, conta.getSenhaHash());
        assertTrue(conta.getSenhaHash().startsWith("{bcrypt}"));
        assertTrue(passwordEncoder.matches(SENHA, conta.getSenhaHash()));
    }

    @Test
    void deveGerarHashesDiferentesParaMesmaSenha() {
        Pessoa primeira = criarPessoa("heytor@example.com", "52998224725");
        Pessoa segunda = criarPessoa("bruno@example.com", "11144477735");

        ContaAcesso contaPrimeira = contaAcessoService.cadastrar(
                primeira.getId(), "heytor", SENHA, "administrador");
        ContaAcesso contaSegunda = contaAcessoService.cadastrar(
                segunda.getId(), "bruno", SENHA, "administrador");

        assertNotEquals(
                contaPrimeira.getSenhaHash(),
                contaSegunda.getSenhaHash()
        );
    }

    @Test
    void deveImpedirLoginDuplicadoIgnorandoMaiusculas() {
        Pessoa primeira = criarPessoa("heytor@example.com", "52998224725");
        Pessoa segunda = criarPessoa("bruno@example.com", "11144477735");

        contaAcessoService.cadastrar(primeira.getId(), "heytor", SENHA, "administrador");

        assertThrows(
                RecursoDuplicadoException.class,
                () -> contaAcessoService.cadastrar(segunda.getId(), "HEYTOR", SENHA, "administrador")
        );
    }

    @Test
    void deveImpedirSegundaContaParaMesmaPessoa() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");

        contaAcessoService.cadastrar(pessoa.getId(), "heytor", SENHA, "administrador");

        assertThrows(
                RecursoDuplicadoException.class,
                () -> contaAcessoService.cadastrar(pessoa.getId(), "heytor.dois", SENHA, "administrador")
        );
    }

    @Test
    void deveRejeitarPessoaInexistenteEPessoaInativa() {
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> contaAcessoService.cadastrar(999999L, "heytor", SENHA, "administrador")
        );

        Pessoa inativa = criarPessoa("heytor@example.com", "52998224725");
        inativa.inativar();

        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.cadastrar(inativa.getId(), "heytor", SENHA, "administrador")
        );
    }

    @Test
    void deveRejeitarSenhaCurtaOuMaiorQueOLimiteDoBcrypt() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");

        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.cadastrar(pessoa.getId(), "heytor", "curta", "administrador")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.cadastrar(
                        pessoa.getId(), "heytor", "ã".repeat(40), "administrador")
        );
    }

    @Test
    void deveAlterarSenhaQuandoSenhaAtualEstaCorreta() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");
        contaAcessoService.cadastrar(pessoa.getId(), "heytor", SENHA, "administrador");

        contaAcessoService.alterarSenha(
                "heytor", SENHA, "molinete-leve-na-pedra-2026");

        ContaAcesso conta = contaAcessoService.buscarPorLogin("heytor");

        assertTrue(passwordEncoder.matches(
                "molinete-leve-na-pedra-2026", conta.getSenhaHash()));
        assertFalse(passwordEncoder.matches(SENHA, conta.getSenhaHash()));
    }

    @Test
    void deveRejeitarAlteracaoComSenhaAtualIncorretaOuNovaSenhaIgual() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");
        contaAcessoService.cadastrar(pessoa.getId(), "heytor", SENHA, "administrador");

        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.alterarSenha(
                        "heytor", "senha-errada-2026", "molinete-leve-na-pedra-2026")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.alterarSenha("heytor", SENHA, SENHA)
        );
    }

    @Test
    void deveLancarExcecaoAoBuscarContaInexistente() {
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> contaAcessoService.buscarPorLogin("ninguem")
        );
    }

    @Test
    @WithMockUser(username = "heytor", roles = "OPERADOR")
    void deveNegarOperacoesAdministrativasParaOperador() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");

        assertThrows(
                AccessDeniedException.class,
                () -> contaAcessoService.cadastrar(pessoa.getId(), "heytor", SENHA, "administrador")
        );
        assertThrows(
                AccessDeniedException.class,
                () -> contaAcessoService.alterarPerfis(
                        1L, Set.of(PerfilAcesso.OPERADOR), "heytor")
        );
        assertThrows(
                AccessDeniedException.class,
                () -> contaAcessoService.alterarStatus(
                        1L, StatusContaAcesso.BLOQUEADA, "heytor")
        );
    }

    @Test
    void deveAlterarPerfisEStatusDeOutraConta() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");
        ContaAcesso conta = contaAcessoService.cadastrar(
                pessoa.getId(), "heytor", SENHA, "administrador");

        contaAcessoService.alterarStatus(
                conta.getId(), StatusContaAcesso.BLOQUEADA, "administrador");

        assertEquals(StatusContaAcesso.BLOQUEADA, conta.getStatus());

        contaAcessoService.alterarStatus(
                conta.getId(), StatusContaAcesso.ATIVA, "administrador");
        contaAcessoService.alterarPerfis(
                conta.getId(),
                Set.of(PerfilAcesso.OPERADOR, PerfilAcesso.ADMINISTRADOR),
                "administrador"
        );

        assertEquals(StatusContaAcesso.ATIVA, conta.getStatus());
        assertTrue(conta.possuiPerfil(PerfilAcesso.ADMINISTRADOR));
    }

    @Test
    void deveRejeitarPerfisVaziosEStatusNulo() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");
        ContaAcesso conta = contaAcessoService.cadastrar(
                pessoa.getId(), "heytor", SENHA, "administrador");

        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.alterarPerfis(
                        conta.getId(), Set.of(), "administrador")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.alterarStatus(
                        conta.getId(), null, "administrador")
        );
    }

    @Test
    void deveProtegerOUltimoAdministradorAtivo() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");
        ContaAcesso unico = contaAcessoService.cadastrar(
                pessoa.getId(), "heytor", SENHA, "administrador");
        contaAcessoService.alterarPerfis(
                unico.getId(), Set.of(PerfilAcesso.ADMINISTRADOR), "administrador");

        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.alterarStatus(
                        unico.getId(), StatusContaAcesso.BLOQUEADA, "administrador")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.alterarPerfis(
                        unico.getId(), Set.of(PerfilAcesso.OPERADOR), "administrador")
        );

        Pessoa outra = criarPessoa("bruno@example.com", "11144477735");
        ContaAcesso segundo = contaAcessoService.cadastrar(
                outra.getId(), "bruno", SENHA, "administrador");
        contaAcessoService.alterarPerfis(
                segundo.getId(), Set.of(PerfilAcesso.ADMINISTRADOR), "administrador");

        contaAcessoService.alterarStatus(
                unico.getId(), StatusContaAcesso.BLOQUEADA, "administrador");

        assertEquals(StatusContaAcesso.BLOQUEADA, unico.getStatus());
    }

    @Test
    void deveImpedirQueOAdministradorRemovaOProprioPerfil() {
        Pessoa pessoa = criarPessoa("heytor@example.com", "52998224725");
        ContaAcesso conta = contaAcessoService.cadastrar(
                pessoa.getId(), "heytor", SENHA, "administrador");
        contaAcessoService.alterarPerfis(
                conta.getId(), Set.of(PerfilAcesso.ADMINISTRADOR), "administrador");

        assertThrows(
                IllegalArgumentException.class,
                () -> contaAcessoService.alterarPerfis(
                        conta.getId(), Set.of(PerfilAcesso.OPERADOR), "Heytor")
        );
    }

    @Test
    void deveLancarExcecaoAoAlterarContaInexistente() {
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> contaAcessoService.alterarPerfis(
                        999999L, Set.of(PerfilAcesso.OPERADOR), "administrador")
        );
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> contaAcessoService.alterarStatus(
                        999999L, StatusContaAcesso.ATIVA, "administrador")
        );
    }
}
