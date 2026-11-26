package com.curso.hefishing.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Infraestrutura", description = "Verificações técnicas da aplicação")
@RestController
@RequestMapping("/api/health")
public class HealthController {

    @Operation(summary = "Verificar disponibilidade", description = "Retorna OK quando a aplicação está em execução.")
    @SecurityRequirements
    @GetMapping
    public String health() {
        return "OK";
    }
}
