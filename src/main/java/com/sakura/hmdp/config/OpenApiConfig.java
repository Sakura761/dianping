package com.sakura.hmdp.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI/Swagger metadata configuration.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI hmdpOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("HMDP API")
                        .description("探索点评平台服务端 API 文档")
                        .version("v1")
                        .contact(new Contact().name("HMDP Team").email("support@example.com"))
                        .license(new License().name("Apache 2.0").url("https://www.apache.org/licenses/LICENSE-2.0")))
                .externalDocs(new ExternalDocumentation()
                        .description("项目 README")
                        .url("https://example.com/hmdp"));
    }
}
