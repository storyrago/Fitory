package com.fitory.product.infra;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger 화면(/swagger-ui.html)에 보이는 API 문서의 제목. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI productOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Fitory product API")
                .version("1-A")
                .description("카테고리, 상품 목록, 상품 상세. 모두 로그인 없이 호출한다."));
    }
}
