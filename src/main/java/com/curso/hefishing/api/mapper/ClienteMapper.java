package com.curso.hefishing.api.mapper;

import com.curso.hefishing.api.dto.ClienteResponse;
import com.curso.hefishing.domain.Cliente;
import org.springframework.stereotype.Component;

@Component
public class ClienteMapper {

    public ClienteResponse toResponse(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getPessoa().getId(),
                cliente.getPessoa().getNome(),
                cliente.getPessoa().getEmail(),
                cliente.getTelefone(),
                cliente.getPessoa().getStatus()
        );
    }
}
