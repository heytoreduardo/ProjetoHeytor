package com.curso.hefishing.repository;

import com.curso.hefishing.domain.Produto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends
        JpaRepository<Produto, Long>,
        JpaSpecificationExecutor<Produto> {

    Optional<Produto> findByCodigoBarras(String codigoBarras);

    boolean existsByCodigoBarras(String codigoBarras);

    List<Produto> findByGrupoId(Long grupoId);

    boolean existsByGrupoId(Long grupoId);

    List<Produto> findByStatus(com.curso.hefishing.domain.Status status);

    @Query("""
            select p
            from Produto p
            join fetch p.grupo
            left join fetch p.fornecedor
            """)
    List<Produto> findAllComRelacionamentos();

    @Query("""
            select p
            from Produto p
            join fetch p.grupo
            left join fetch p.fornecedor
            where p.id = :id
            """)
    Optional<Produto> findByIdComRelacionamentos(Long id);

    @Override
    @EntityGraph(attributePaths = {"grupo", "fornecedor"})
    Page<Produto> findAll(
            Specification<Produto> specification,
            Pageable pageable);
}
