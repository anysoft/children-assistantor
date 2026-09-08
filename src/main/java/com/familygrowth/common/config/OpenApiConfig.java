package com.familygrowth.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.*;

@Configuration
public class OpenApiConfig {
    @Bean OpenAPI familyGrowthOpenApi() {
        return new OpenAPI().info(new Info().title("children-assistantor API").version("v1")
                .description("儿童健康成长与家庭管理平台后端接口"));
    }
}
