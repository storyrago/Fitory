package com.fitory.product.api;

import com.fitory.product.application.ApiException;
import com.fitory.product.application.ErrorCode;
import com.fitory.product.search.IndexRebuilder;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 검색 색인을 새로 만든다. 브랜드나 search_words를 더해 사전을 바꾼 뒤, DB를 덤프로 되돌린 뒤에 직접 부른다.
 * nginx가 /internal/ 주소를 외부에 전달하지 않는다.
 */
@Hidden
@RestController
public class InternalSearchController {

    private final IndexRebuilder rebuilder;

    public InternalSearchController(IndexRebuilder rebuilder) {
        this.rebuilder = rebuilder;
    }

    /** 뒤에서 시작하고 바로 202를 준다. 결과는 로그에 남는다. */
    @PostMapping("/internal/search/reindex")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void reindex() {
        if (!rebuilder.start()) {
            throw new ApiException(ErrorCode.REINDEX_RUNNING);
        }
    }
}
