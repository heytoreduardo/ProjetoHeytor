package com.curso.hefishing.repository;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.PerfilAcesso;
import com.curso.hefishing.domain.StatusContaAcesso;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ContaAcessoRepository extends JpaRepository<ContaAcesso, Long> {

    boolean existsByLoginIgnoreCase(String login);

    boolean existsByPessoaId(Long pessoaId);

    @EntityGraph(attributePaths = {"pessoa", "perfis"})
    Optional<ContaAcesso> findByLoginIgnoreCase(String login);

    @EntityGraph(attributePaths = {"pessoa", "perfis"})
    @Query("select c from ContaAcesso c where c.id = :id")
    Optional<ContaAcesso> buscarDetalhadaPorId(@Param("id") Long id);

    @Query("""
            select count(c) from ContaAcesso c
            where :perfil member of c.perfis
              and c.status = :status
            """)
    long contarPorPerfilEStatus(
            @Param("perfil") PerfilAcesso perfil,
            @Param("status") StatusContaAcesso status);
}
