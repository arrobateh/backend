package br.com.loghub.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("LogHub Sales API")
                        .description("REST API for automotive parts sales system")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("LogHub Team")
                                .email("contato@loghub.com")));
    }
}
