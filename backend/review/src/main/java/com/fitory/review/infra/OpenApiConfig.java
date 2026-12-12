package com.fitory.review.infra;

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
    OpenAPI reviewOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Fitory review API")
                        .version("3-A")
                        .description("후기 쓰기·고치기·지우기, 사진 업로드 주소, 상품 후기 목록. 상품 후기 목록 외에는 로그인이 필요하다. "
                                + "member의 로그인 API로 받은 access_token 쿠키를 넣어 호출한다."))
                .components(new Components().addSecuritySchemes("cookieAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("access_token")));
    }
}
