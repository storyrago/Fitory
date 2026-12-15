package com.fitory.product.application;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 브랜드 페이지 머리말. 소개와 로고는 5-C에서 판매자가 쓴다. */
@Service
public class BrandQueryService {

    private final JdbcClient jdbc;

    public BrandQueryService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public BrandView brand(long id) {
        return jdbc.sql("SELECT id, name FROM brands WHERE id = ?")
                .param(id)
                .query((rs, n) -> new BrandView(rs.getLong("id"), rs.getString("name")))
                .optional()
                .orElseThrow(() -> new ApiException(ErrorCode.BRAND_NOT_FOUND));
    }
}
