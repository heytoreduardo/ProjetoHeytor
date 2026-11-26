package com.curso.hefishing.service;

import com.curso.hefishing.domain.Colaborador;
import com.curso.hefishing.domain.FuncaoColaborador;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.repository.ColaboradorRepository;
import com.curso.hefishing.repository.PessoaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;

@Service
public class ColaboradorService {

    private final ColaboradorRepository colaboradorRepository;
    private final PessoaRepository pessoaRepository;

    public ColaboradorService(
            ColaboradorRepository colaboradorRepository,
            PessoaRepository pessoaRepository) {
        this.colaboradorRepository = colaboradorRepository;
        this.pessoaRepository = pessoaRepository;
    }

    @Transactional
    public Colaborador cadastrar(
            Long pessoaId,
            String matricula,
            FuncaoColaborador funcao,
            LocalDate dataAdmissao) {

        Pessoa pessoa = pessoaRepository.findById(pessoaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Pessoa não encontrada: " + pessoaId
                ));

        if (pessoa.getStatus() != Status.ATIVO) {
            throw new IllegalArgumentException("Pessoa deve estar ativa");
        }

        if (colaboradorRepository.existsByPessoaId(pessoaId)) {
            throw new RecursoDuplicadoException(
                    "Pessoa já possui vínculo de colaborador"
            );
        }

        Colaborador colaborador = new Colaborador(
                pessoa,
                matricula,
                funcao,
                dataAdmissao
        );

        if (colaboradorRepository.existsByMatricula(colaborador.getMatricula())) {
            throw new RecursoDuplicadoException(
                    "Já existe um colaborador com a matrícula: "
                            + colaborador.getMatricula()
            );
        }

        return colaboradorRepository.save(colaborador);
    }

    @Transactional(readOnly = true)
    public Colaborador buscarPorId(Long id) {
        return colaboradorRepository.findOneById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Colaborador não encontrado: " + id
                ));
    }

    @Transactional
    public Colaborador alterar(
            Long id,
            String matricula,
            FuncaoColaborador funcao) {

        String matriculaNormalizada = matricula == null ? null : matricula.trim();

        if (colaboradorRepository.existsByMatriculaAndIdNot(
                matriculaNormalizada, id)) {
            throw new RecursoDuplicadoException(
                    "Já existe um colaborador com a matrícula: "
                            + matriculaNormalizada
            );
        }

        Colaborador colaborador = buscarPorId(id);
        colaborador.alterarDados(matriculaNormalizada, funcao);

        return colaborador;
    }

    @Transactional(readOnly = true)
    public Page<Colaborador> pesquisar(
            String nome,
            FuncaoColaborador funcao,
            Pageable pageable) {

        validarOrdenacao(pageable, Set.of(
                "id", "matricula", "funcao", "dataAdmissao", "pessoa.nome"
        ));

        Specification<Colaborador> filtros =
                (root, query, cb) -> cb.conjunction();

        if (nome != null && !nome.isBlank()) {
            String trecho = "%" + nome.trim().toLowerCase(Locale.ROOT) + "%";
            filtros = filtros.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("pessoa").get("nome")), trecho));
        }

        if (funcao != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("funcao"), funcao));
        }

        return colaboradorRepository.findAll(filtros, pageable);
    }

    private void validarOrdenacao(
            Pageable pageable,
            Set<String> camposPermitidos) {

        pageable.getSort().forEach(ordem -> {
            if (!camposPermitidos.contains(ordem.getProperty())) {
                throw new IllegalArgumentException(
                        "Campo de ordenação inválido: " + ordem.getProperty()
                );
            }
        });
    }
}
