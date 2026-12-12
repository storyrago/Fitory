package com.fitory.review.infra.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fitory.review.application.product.ProductNotFoundException;
import com.fitory.review.application.product.ProductUnavailableException;
import com.fitory.review.application.product.VariantInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** size가 쓰는 /internal/variants/{id}/size-info를 그대로 부르고 필요한 네 값만 읽는다. */
@Component
public class HttpProductClient implements ProductClient {

    private static final Logger log = LoggerFactory.getLogger(HttpProductClient.class);

    private final RestClient productClient;

    public HttpProductClient(@Qualifier("productClient") RestClient productClient) {
        this.productClient = productClient;
    }

    @Override
    public VariantInfo variant(long variantId) {
        VariantBody b;
        try {
            b = productClient.get().uri("/internal/variants/{id}/size-info", variantId).retrieve().body(VariantBody.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ProductNotFoundException(variantId);
        } catch (RestClientException e) {
            log.warn("product에 상품 정보를 묻지 못했습니다. variant {}: {}", variantId, e.getMessage());
            throw new ProductUnavailableException("product에 상품 정보를 묻지 못했습니다: " + variantId, e);
        }
        // 형태가 어긋난 응답은 DB 제약 위반으로 늦게 터지기 전에 여기서 막는다
        if (b == null || b.productId() == null || blank(b.brandName()) || blank(b.productName()) || blank(b.sizeLabel())) {
            throw new ProductUnavailableException("product 응답에 필요한 값이 없습니다: " + variantId, null);
        }
        return new VariantInfo(b.productId(), b.brandName(), b.productName(), b.sizeLabel());
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record VariantBody(Long productId, String brandName, String productName, String sizeLabel) {
    }
}
