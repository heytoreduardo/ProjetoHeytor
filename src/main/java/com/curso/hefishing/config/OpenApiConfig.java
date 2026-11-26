package com.curso.hefishing.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI heFishingOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("HeFishing API")
                        .description("API para cadastro de produtos, grupos, "
                                + "fornecedores, pessoas, clientes, colaboradores, "
                                + "vendas e movimentações de estoque "
                                + "de uma loja de artigos de pesca.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Heytor Eduardo")));
    }
}
