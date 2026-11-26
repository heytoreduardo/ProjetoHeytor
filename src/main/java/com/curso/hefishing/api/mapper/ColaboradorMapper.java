package com.curso.hefishing.api.mapper;

import com.curso.hefishing.api.dto.ColaboradorResponse;
import com.curso.hefishing.domain.Colaborador;
import org.springframework.stereotype.Component;

@Component
public class ColaboradorMapper {

    public ColaboradorResponse toResponse(Colaborador colaborador) {
        return new ColaboradorResponse(
                colaborador.getId(),
                colaborador.getPessoa().getId(),
                colaborador.getPessoa().getNome(),
                colaborador.getMatricula(),
                colaborador.getFuncao(),
                colaborador.getDataAdmissao()
        );
    }
}
