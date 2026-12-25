package com.perego.metaflow.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI 3 / Swagger UI metadata for the MetaFlow API.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI metaFlowOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MetaFlow API")
                        .version("v1")
                        .description("Modular personal performance platform — v1: Workouts & Body Metrics."));
    }
}
