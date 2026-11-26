package com.curso.hefishing.api.mapper;

import com.curso.hefishing.api.dto.EventoSegurancaResponse;
import com.curso.hefishing.domain.EventoSeguranca;
import org.springframework.stereotype.Component;

@Component
public class EventoSegurancaMapper {

    public EventoSegurancaResponse toResponse(EventoSeguranca evento) {
        return new EventoSegurancaResponse(
                evento.getId(),
                evento.getTipo(),
                evento.getOcorridoEm(),
                evento.getAtorContaId(),
                evento.getAlvoContaId(),
                evento.getEnderecoOrigem()
        );
    }
}
