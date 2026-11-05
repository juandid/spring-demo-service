package com.juandid.spring_demo_service.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {

    @Bean
    fun demoOpenApi(): OpenAPI =
        OpenAPI().info(
            Info()
                .title("Spring Demo Service")
                .description(
                    "Demo endpoints for generating structured logs and Prometheus metrics. " +
                        "Trigger them from this Swagger UI and watch the console (JSON logs) " +
                        "and /actuator/prometheus (metrics) react."
                )
                .version("0.0.1")
        )
}
