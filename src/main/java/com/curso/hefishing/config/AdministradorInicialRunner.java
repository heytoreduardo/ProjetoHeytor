package com.curso.hefishing.config;

import com.curso.hefishing.service.AdministradorInicialService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "app.security.initial-admin.enabled",
        havingValue = "true")
public class AdministradorInicialRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(
            AdministradorInicialRunner.class);

    private final AdministradorInicialService administradorInicialService;
    private final AdministradorInicialProperties properties;

    public AdministradorInicialRunner(
            AdministradorInicialService administradorInicialService,
            AdministradorInicialProperties properties) {
        this.administradorInicialService = administradorInicialService;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        administradorInicialService.criarSeNecessario(properties)
                .ifPresent(conta -> LOGGER.info(
                        "Administrador inicial criado para o login {}. "
                                + "Desative INITIAL_ADMIN_ENABLED após a primeira execução.",
                        conta.getLogin()));
    }
}
