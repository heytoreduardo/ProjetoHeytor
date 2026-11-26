package com.curso.hefishing.api.mapper;

import com.curso.hefishing.api.dto.PessoaRequest;
import com.curso.hefishing.api.dto.PessoaResponse;
import com.curso.hefishing.domain.Pessoa;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class PessoaMapper {

    public Pessoa toEntity(PessoaRequest request) {
        return new Pessoa(
                request.nome(),
                request.email(),
                request.cpf(),
                LocalDate.now()
        );
    }

    public PessoaResponse toResponse(Pessoa pessoa) {
        return new PessoaResponse(
                pessoa.getId(),
                pessoa.getNome(),
                pessoa.getEmail(),
                pessoa.getCpf(),
                pessoa.getDataCadastro(),
                pessoa.getStatus()
        );
    }
}
