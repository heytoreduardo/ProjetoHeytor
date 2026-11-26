package com.curso.hefishing.security;

import com.curso.hefishing.domain.ContaAcesso;
import com.curso.hefishing.repository.ContaAcessoRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContaAcessoUserDetailsService implements UserDetailsService {

    private final ContaAcessoRepository contaAcessoRepository;

    public ContaAcessoUserDetailsService(
            ContaAcessoRepository contaAcessoRepository) {
        this.contaAcessoRepository = contaAcessoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String login) {
        ContaAcesso conta = contaAcessoRepository.findByLoginIgnoreCase(login)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Login ou senha inválidos"
                ));

        String[] autoridades = conta.getPerfis().stream()
                .map(perfil -> "ROLE_" + perfil.name())
                .toArray(String[]::new);

        return User.withUsername(conta.getLogin())
                .password(conta.getSenhaHash())
                .authorities(autoridades)
                .disabled(!conta.podeAutenticar())
                .build();
    }
}
