package com.flashcampaign.catalog.common.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "FlashCampaign Promotion Catalog API",
                version = "v1",
                description = "APIs for managing promotional campaigns and versioned offers."
        )
)
public class OpenApiConfig {
}
