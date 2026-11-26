package com.curso.hefishing;

import com.curso.hefishing.domain.GrupoProduto;
import com.curso.hefishing.domain.Produto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class IntegridadeBancoTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @Transactional
    void deveRejeitarSaldoEstoqueNegativoNoBanco() {
        GrupoProduto grupo = new GrupoProduto("Iscas de Pesca");

        Produto produto = new Produto(
                "7899876543210",
                "Isca artificial teste",
                new BigDecimal("5.000"),
                new BigDecimal("39.90"),
                LocalDate.now()
        );

        grupo.adicionarProduto(produto);

        entityManager.persist(grupo);
        entityManager.persist(produto);
        entityManager.flush();

        assertThrows(
                Exception.class,
                () -> entityManager.createNativeQuery(
                        "UPDATE produto SET saldo_estoque = -1 WHERE id = :id"
                ).setParameter("id", produto.getId())
                 .executeUpdate()
        );
    }

    @Test
    @Transactional
    void deveRejeitarNomeDeGrupoDuplicadoIgnorandoMaiusculas() {
        jdbcTemplate.update(
                "INSERT INTO grupo_produto (nome, status) VALUES (?, 'ATIVO')",
                "Anzois"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO grupo_produto (nome, status) VALUES (?, 'ATIVO')",
                        " ANZOIS "
                )
        );
    }

    @Test
    @Transactional
    void deveRejeitarLoginDuplicadoIgnorandoMaiusculasEEspacos() {
        jdbcTemplate.update(
                "INSERT INTO pessoa (nome, email, cpf, data_cadastro, status) "
                        + "VALUES ('Heytor', 'heytor@example.com', '52998224725', CURRENT_DATE, 'ATIVO')"
        );
        jdbcTemplate.update(
                "INSERT INTO pessoa (nome, email, cpf, data_cadastro, status) "
                        + "VALUES ('Bruno', 'bruno@example.com', '11144477735', CURRENT_DATE, 'ATIVO')"
        );
        jdbcTemplate.update(
                "INSERT INTO conta_acesso (pessoa_id, login, senha_hash, status) "
                        + "SELECT id, 'heytor', '{bcrypt}hash', 'ATIVA' FROM pessoa WHERE cpf = '52998224725'"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO conta_acesso (pessoa_id, login, senha_hash, status) "
                                + "SELECT id, ' HEYTOR ', '{bcrypt}hash', 'ATIVA' FROM pessoa WHERE cpf = '11144477735'"
                )
        );
    }

    @Test
    @Transactional
    void deveRejeitarStatusDeContaAcessoDesconhecido() {
        jdbcTemplate.update(
                "INSERT INTO pessoa (nome, email, cpf, data_cadastro, status) "
                        + "VALUES ('Heytor', 'heytor@example.com', '52998224725', CURRENT_DATE, 'ATIVO')"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO conta_acesso (pessoa_id, login, senha_hash, status) "
                                + "SELECT id, 'heytor', '{bcrypt}hash', 'SUSPENSA' FROM pessoa"
                )
        );
    }
}
