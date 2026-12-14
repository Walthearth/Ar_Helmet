package com.example.train_operate.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;

@Configuration
public class SwaggerConfig {

    /**
     * 自定义OpenAPI配置，添加安全方案
     * 这样会在Swagger UI中显示"Authorize"按钮
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("列控巡检系统接口文档")
                        .version("1.0.0")
                        .description("列控巡检系统接口文档"))
                .addSecurityItem(new SecurityRequirement().addList("Authorization"))
                .components(new io.swagger.v3.oas.models.Components()
                        .addSecuritySchemes("Authorization",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("Authorization")
                                        .description("身份认证令牌")));
    }

    /**
     * 为所有接口添加全局请求头参数
     * 这样会在每个接口的参数列表中显示Authorization请求头
     */
    @Bean
    public OperationCustomizer addGlobalHeader() {
        return (Operation operation, HandlerMethod handlerMethod) -> {
            // Authorization 请求头 - 这是为了在文档中显示
            Parameter authorizationHeader = new Parameter()
                    .in("header")
                    .name("Authorization")
                    .description("身份认证令牌")
                    .required(false)
                    .schema(new StringSchema());
            operation.addParametersItem(authorizationHeader);

            // 为每个操作添加安全需求 - 这样Swagger UI会自动将Authorize中的值添加到请求头
            operation.addSecurityItem(new SecurityRequirement().addList("Authorization"));

            return operation;
        };
    }
}