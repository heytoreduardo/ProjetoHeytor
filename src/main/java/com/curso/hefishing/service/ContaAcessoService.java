package com.curso.hefishing.service;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.domain.PerfilAcesso;
import com.curso.hefishing.domain.Pessoa;
import com.curso.hefishing.domain.Status;
import com.curso.hefishing.domain.StatusContaAcesso;
import com.curso.hefishing.domain.TipoEventoSeguranca;
import com.curso.hefishing.repository.ContaAcessoRepository;
import com.curso.hefishing.repository.PessoaRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@Service
public class ContaAcessoService {

    private static final int TAMANHO_MINIMO_SENHA = 12;
    private static final int LIMITE_SENHA_BYTES = 72;

    private final ContaAcessoRepository contaAcessoRepository;
    private final PessoaRepository pessoaRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaSegurancaService auditoriaService;

    public ContaAcessoService(
            ContaAcessoRepository contaAcessoRepository,
            PessoaRepository pessoaRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaSegurancaService auditoriaService) {
        this.contaAcessoRepository = contaAcessoRepository;
        this.pessoaRepository = pessoaRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ContaAcesso cadastrar(
            Long pessoaId,
            String login,
            String senha,
            String loginAdministrador) {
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

        ContaAcesso salva = contaAcessoRepository.save(conta);

        auditoriaService.registrar(
                TipoEventoSeguranca.CONTA_CRIADA,
                buscarContaId(loginAdministrador),
                salva.getId(),
                null,
                null
        );

        return salva;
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

        auditoriaService.registrar(
                TipoEventoSeguranca.SENHA_ALTERADA,
                conta.getId(),
                conta.getId(),
                null,
                null
        );
    }

    @Transactional
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ContaAcesso alterarPerfis(
            Long contaId,
            Set<PerfilAcesso> perfis,
            String loginAdministrador) {
        ContaAcesso conta = buscarDetalhada(contaId);

        boolean removeAdministrador = conta.possuiPerfil(PerfilAcesso.ADMINISTRADOR)
                && (perfis == null || !perfis.contains(PerfilAcesso.ADMINISTRADOR));

        if (removeAdministrador
                && conta.getLogin().equalsIgnoreCase(loginAdministrador)) {
            throw new IllegalArgumentException(
                    "O administrador não pode remover o próprio perfil administrativo"
            );
        }

        if (removeAdministrador && quantidadeAdministradoresAtivos() <= 1) {
            throw new IllegalArgumentException(
                    "O sistema deve manter ao menos um administrador ativo"
            );
        }

        conta.substituirPerfis(perfis);

        auditoriaService.registrar(
                TipoEventoSeguranca.PERFIS_ALTERADOS,
                buscarContaId(loginAdministrador),
                conta.getId(),
                null,
                null
        );

        return conta;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ContaAcesso alterarStatus(
            Long contaId,
            StatusContaAcesso status,
            String loginAdministrador) {
        if (status == null) {
            throw new IllegalArgumentException("Status é obrigatório");
        }

        ContaAcesso conta = buscarDetalhada(contaId);

        if (status == StatusContaAcesso.BLOQUEADA
                && conta.getLogin().equalsIgnoreCase(loginAdministrador)) {
            throw new IllegalArgumentException(
                    "O administrador não pode bloquear a própria conta"
            );
        }

        if (status == StatusContaAcesso.BLOQUEADA
                && conta.getStatus() == StatusContaAcesso.ATIVA
                && conta.possuiPerfil(PerfilAcesso.ADMINISTRADOR)
                && quantidadeAdministradoresAtivos() <= 1) {
            throw new IllegalArgumentException(
                    "O sistema deve manter ao menos um administrador ativo"
            );
        }

        if (status == StatusContaAcesso.ATIVA) {
            conta.ativar();
        } else {
            conta.bloquear();
        }

        auditoriaService.registrar(
                TipoEventoSeguranca.STATUS_ALTERADO,
                buscarContaId(loginAdministrador),
                conta.getId(),
                null,
                null
        );

        return conta;
    }

    private ContaAcesso buscarDetalhada(Long id) {
        return contaAcessoRepository.buscarDetalhadaPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Conta de acesso não encontrada"
                ));
    }

    private Long buscarContaId(String login) {
        return contaAcessoRepository.findByLoginIgnoreCase(login)
                .map(ContaAcesso::getId)
                .orElse(null);
    }

    private long quantidadeAdministradoresAtivos() {
        return contaAcessoRepository.contarPorPerfilEStatus(
                PerfilAcesso.ADMINISTRADOR,
                StatusContaAcesso.ATIVA
        );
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
