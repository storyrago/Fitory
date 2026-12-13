package com.fitory.ranking.infra;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger 화면(/swagger-ui.html)에 보이는 API 문서의 제목과 인증 방식. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI rankingOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Fitory ranking API")
                        .version("4")
                        .description("베스트(최근 30일 판매량순)와 이건 어때요?(흔한 상품을 뺀 추천), 상품 조회 기록. "
                                + "조회 기록만 로그인이 필요하다. member의 로그인 API로 받은 access_token 쿠키를 넣어 호출한다."))
                .components(new Components().addSecuritySchemes("cookieAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("access_token")));
    }
}
