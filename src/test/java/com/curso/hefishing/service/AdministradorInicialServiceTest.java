package com.curso.hefishing.service;

import com.curso.hefishing.config.AdministradorInicialProperties;
import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.PerfilAcesso;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.repository.ContaAcessoRepository;
import com.curso.hefishing.repository.PessoaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AdministradorInicialServiceTest {

    private static final String SENHA = "isca-viva-no-rio-2026";

    @Autowired
    private AdministradorInicialService administradorInicialService;

    @Autowired
    private ContaAcessoRepository contaAcessoRepository;

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private AdministradorInicialProperties propriedades(String senha) {
        return new AdministradorInicialProperties(
                true,
                "Administrador HeFishing",
                "administrador@example.com",
                "52998224725",
                "administrador",
                senha
        );
    }

    @Test
    void deveCriarAdministradorInicialUmaUnicaVez() {
        AdministradorInicialProperties propriedades = propriedades(SENHA);

        Optional<ContaAcesso> criada =
                administradorInicialService.criarSeNecessario(propriedades);

        assertTrue(criada.isPresent());
        assertTrue(criada.orElseThrow().possuiPerfil(PerfilAcesso.OPERADOR));
        assertTrue(criada.orElseThrow().possuiPerfil(PerfilAcesso.ADMINISTRADOR));
        assertTrue(passwordEncoder.matches(
                SENHA, criada.orElseThrow().getSenhaHash()));
        assertTrue(
                administradorInicialService.criarSeNecessario(propriedades).isEmpty()
        );
        assertEquals(1, contaAcessoRepository.count());
    }

    @Test
    void deveExigirTodosOsCamposEUmaSenhaValida() {
        assertThrows(
                IllegalStateException.class,
                () -> administradorInicialService.criarSeNecessario(
                        new AdministradorInicialProperties(
                                true, "", "", "", "", ""))
        );
        assertThrows(
                IllegalStateException.class,
                () -> administradorInicialService.criarSeNecessario(
                        propriedades("curta"))
        );
        assertThrows(
                IllegalStateException.class,
                () -> administradorInicialService.criarSeNecessario(
                        propriedades("ã".repeat(40)))
        );
    }

    @Test
    void deveRejeitarCpfOuEmailJaCadastrados() {
        pessoaRepository.save(new Pessoa(
                "Heytor Eduardo",
                "administrador@example.com",
                "11144477735",
                LocalDate.now()
        ));

        assertThrows(
                IllegalStateException.class,
                () -> administradorInicialService.criarSeNecessario(
                        propriedades(SENHA))
        );
    }
}
