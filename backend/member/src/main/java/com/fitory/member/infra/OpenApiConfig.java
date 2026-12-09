package com.fitory.member.infra;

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
    OpenAPI memberOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Fitory member API")
                        .version("1-A")
                        .description("가입, 로그인, 회원정보, 배송지, 탈퇴. "
                                + "자물쇠가 붙은 API는 로그인 API를 먼저 실행해 access_token 쿠키를 받은 뒤 호출한다."))
                .components(new Components().addSecuritySchemes("cookieAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("access_token")));
    }
}
