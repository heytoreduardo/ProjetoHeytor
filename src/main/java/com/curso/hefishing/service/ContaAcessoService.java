package com.curso.hefishing.service;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.repository.ContaAcessoRepository;
import com.curso.hefishing.repository.PessoaRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class ContaAcessoService {

    private static final int TAMANHO_MINIMO_SENHA = 12;
    private static final int LIMITE_SENHA_BYTES = 72;

    private final ContaAcessoRepository contaAcessoRepository;
    private final PessoaRepository pessoaRepository;
    private final PasswordEncoder passwordEncoder;

    public ContaAcessoService(
            ContaAcessoRepository contaAcessoRepository,
            PessoaRepository pessoaRepository,
            PasswordEncoder passwordEncoder) {
        this.contaAcessoRepository = contaAcessoRepository;
        this.pessoaRepository = pessoaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ContaAcesso cadastrar(Long pessoaId, String login, String senha) {
        validarSenha(senha);

        Pessoa pessoa = pessoaRepository.findById(pessoaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Pessoa não encontrada: " + pessoaId
                ));

        if (pessoa.getStatus() != Status.ATIVO) {
            throw new IllegalArgumentException("Pessoa deve estar ativa");
        }

        if (contaAcessoRepository.existsByPessoaId(pessoaId)) {
            throw new RecursoDuplicadoException(
                    "Pessoa já possui conta de acesso"
            );
        }

        ContaAcesso conta = new ContaAcesso(
                pessoa,
                login,
                passwordEncoder.encode(senha)
        );

        if (contaAcessoRepository.existsByLoginIgnoreCase(conta.getLogin())) {
            throw new RecursoDuplicadoException("Login já cadastrado");
        }

        return contaAcessoRepository.save(conta);
    }

    @Transactional(readOnly = true)
    public ContaAcesso buscarPorLogin(String login) {
        return contaAcessoRepository.findByLoginIgnoreCase(login)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Conta de acesso não encontrada"
                ));
    }

    @Transactional
    public void alterarSenha(String login, String senhaAtual, String novaSenha) {
        validarSenha(novaSenha);

        ContaAcesso conta = buscarPorLogin(login);

        if (!passwordEncoder.matches(senhaAtual, conta.getSenhaHash())) {
            throw new IllegalArgumentException("Senha atual inválida");
        }

        if (passwordEncoder.matches(novaSenha, conta.getSenhaHash())) {
            throw new IllegalArgumentException(
                    "Nova senha deve ser diferente da senha atual"
            );
        }

        conta.alterarSenha(passwordEncoder.encode(novaSenha));
    }

    private void validarSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new IllegalArgumentException(
                    "Senha deve possuir ao menos 12 caracteres"
            );
        }

        if (senha.getBytes(StandardCharsets.UTF_8).length > LIMITE_SENHA_BYTES) {
            throw new IllegalArgumentException(
                    "Senha deve possuir no máximo 72 bytes em UTF-8"
            );
        }
    }
}
