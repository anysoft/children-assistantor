package com.familygrowth.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.*;

@Configuration
public class OpenApiConfig {
    @Bean OpenAPI familyGrowthOpenApi() {
        return new OpenAPI().components(new Components()
                .addSecuritySchemes("AgentApiKey", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER).name("X-API-Key")
                        .description("账号设置创建的 API Key，仅用于 /api/v1/agent/**")))
                .info(new Info().title("children-assistantor API").version("v1")
                .description("儿童健康成长与家庭管理平台后端接口"));
    }
}
