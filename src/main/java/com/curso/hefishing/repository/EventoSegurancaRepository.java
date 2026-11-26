package com.curso.hefishing.repository;

import com.curso.hefishing.domain.EventoSeguranca;
import com.curso.hefishing.domain.TipoEventoSeguranca;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoSegurancaRepository
        extends JpaRepository<EventoSeguranca, Long> {

    long countByTipo(TipoEventoSeguranca tipo);

    Page<EventoSeguranca> findByTipo(TipoEventoSeguranca tipo, Pageable pageable);
}
