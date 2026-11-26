package com.curso.hefishing.service;

import com.curso.hefishing.domain.EventoSeguranca;
import com.curso.hefishing.domain.TipoEventoSeguranca;
import com.curso.hefishing.repository.EventoSegurancaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Set;

@Service
public class AuditoriaSegurancaService {

    private final EventoSegurancaRepository eventoRepository;
    private final Clock clock;

    public AuditoriaSegurancaService(
            EventoSegurancaRepository eventoRepository,
            Clock clock) {
        this.eventoRepository = eventoRepository;
        this.clock = clock;
    }

    @Transactional
    public void registrar(
            TipoEventoSeguranca tipo,
            Long atorContaId,
            Long alvoContaId,
            String identificadorHash,
            String enderecoOrigem) {
        eventoRepository.save(new EventoSeguranca(
                tipo,
                clock.instant(),
                atorContaId,
                alvoContaId,
                identificadorHash,
                enderecoOrigem
        ));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Page<EventoSeguranca> consultar(
            TipoEventoSeguranca tipo,
            Pageable pageable) {
        validarOrdenacao(pageable, Set.of("id", "tipo", "ocorridoEm"));

        if (tipo == null) {
            return eventoRepository.findAll(pageable);
        }

        return eventoRepository.findByTipo(tipo, pageable);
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
