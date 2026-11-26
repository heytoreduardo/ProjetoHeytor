package com.curso.hefishing.service;

import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.repository.PessoaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

@Service
public class PessoaService {

    private final PessoaRepository pessoaRepository;

    public PessoaService(PessoaRepository pessoaRepository) {
        this.pessoaRepository = pessoaRepository;
    }

    @Transactional
    public Pessoa cadastrar(Pessoa pessoa) {
        validarUnicidade(pessoa.getCpf(), pessoa.getEmail(), null);

        return pessoaRepository.save(pessoa);
    }

    @Transactional(readOnly = true)
    public Pessoa buscarPorId(Long id) {
        return pessoaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Pessoa não encontrada: " + id
                ));
    }

    @Transactional
    public Pessoa alterar(Long id, String nome, String email, String cpf) {
        Pessoa pessoa = buscarPorId(id);

        validarUnicidade(
                cpf == null ? null : cpf.trim(),
                email == null ? null : email.trim(),
                id
        );

        pessoa.alterarDados(nome, email, cpf);

        return pessoa;
    }

    @Transactional
    public Pessoa alterarStatus(Long id, Status status) {
        Pessoa pessoa = buscarPorId(id);

        if (status == Status.ATIVO) {
            pessoa.ativar();
        } else {
            pessoa.inativar();
        }

        return pessoa;
    }

    @Transactional(readOnly = true)
    public Page<Pessoa> pesquisar(
            String nome,
            String cpf,
            Status status,
            Pageable pageable) {

        validarOrdenacao(pageable, Set.of(
                "id", "nome", "email", "cpf", "dataCadastro", "status"
        ));

        Specification<Pessoa> filtros =
                (root, query, cb) -> cb.conjunction();

        if (nome != null && !nome.isBlank()) {
            String trecho = "%" + nome.trim().toLowerCase(Locale.ROOT) + "%";
            filtros = filtros.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("nome")), trecho));
        }

        if (cpf != null && !cpf.isBlank()) {
            String documento = cpf.trim();
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("cpf"), documento));
        }

        if (status != null) {
            filtros = filtros.and((root, query, cb) ->
                    cb.equal(root.get("status"), status));
        }

        return pessoaRepository.findAll(filtros, pageable);
    }

    private void validarUnicidade(String cpf, String email, Long idAtual) {
        boolean cpfDuplicado = idAtual == null
                ? pessoaRepository.existsByCpf(cpf)
                : pessoaRepository.existsByCpfAndIdNot(cpf, idAtual);

        boolean emailDuplicado = idAtual == null
                ? pessoaRepository.existsByEmailIgnoreCase(email)
                : pessoaRepository.existsByEmailIgnoreCaseAndIdNot(email, idAtual);

        if (cpfDuplicado) {
            throw new RecursoDuplicadoException("CPF já cadastrado");
        }

        if (emailDuplicado) {
            throw new RecursoDuplicadoException("E-mail já cadastrado");
        }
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
