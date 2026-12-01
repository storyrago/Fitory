package com.fitory.order.infra.client;

import com.fitory.order.application.ApiException;
import com.fitory.order.application.ErrorCode;
import com.fitory.order.application.ProductCatalog;
import com.fitory.order.application.VariantInfo;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpProductCatalog implements ProductCatalog {

    private static final Logger log = LoggerFactory.getLogger(HttpProductCatalog.class);

    private final RestClient productClient;

    public HttpProductCatalog(@Qualifier("productClient") RestClient productClient) {
        this.productClient = productClient;
    }

    @Override
    public Map<Long, VariantInfo> findVariants(Collection<Long> variantIds) {
        if (variantIds.isEmpty()) {
            return Map.of();
        }
        String ids = variantIds.stream().distinct().map(String::valueOf).collect(Collectors.joining(","));
        try {
            VariantInfo[] found = productClient.get()
                    .uri(uri -> uri.path("/internal/variants").queryParam("ids", ids).build())
                    .retrieve()
                    .body(VariantInfo[].class);
            return Arrays.stream(found == null ? new VariantInfo[0] : found)
                    .collect(Collectors.toMap(VariantInfo::variantId, Function.identity()));
        } catch (RestClientException e) {
            log.warn("product에 사이즈 옵션을 묻지 못했습니다: {}", e.getMessage());
            throw new ApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
        }
    }
}
