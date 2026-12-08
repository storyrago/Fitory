package com.fitory.order.seed;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.OptionalLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * member의 내부 API로 회원 번호를, product의 공개 API로 사이즈 옵션을 찾는다.
 * 시드 데이터는 서비스마다 번호가 달라질 수 있어서 번호를 고정하지 않고 실행할 때 찾는다.
 */
@Component
@Profile("dev")
public class HttpSeedSource implements SeedSource {

    private static final Logger log = LoggerFactory.getLogger(HttpSeedSource.class);
    private static final int MAX_PAGES = 5;

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MemberId(long id) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductItem(long id, boolean soldOut) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductPage(List<ProductItem> items, int totalPages) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Size(long variantId, String label) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SizeChart(List<Size> sizes) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductDetail(long id, String fit, SizeChart sizeChart) {}

    private final RestClient memberClient;
    private final RestClient productClient;

    public HttpSeedSource(@Qualifier("memberClient") RestClient memberClient,
                          @Qualifier("productClient") RestClient productClient) {
        this.memberClient = memberClient;
        this.productClient = productClient;
    }

    @Override
    public OptionalLong memberIdByEmail(String email) {
        try {
            MemberId found = memberClient.get()
                    .uri(uri -> uri.path("/internal/members").queryParam("email", email).build())
                    .retrieve()
                    .body(MemberId.class);
            return found == null ? OptionalLong.empty() : OptionalLong.of(found.id());
        } catch (HttpClientErrorException.NotFound e) {
            return OptionalLong.empty();
        }
    }

    @Override
    public OptionalLong findVariant(String category, String subType, String fit, List<String> labels) {
        OptionalLong otherFit = OptionalLong.empty();
        for (int page = 1; page <= MAX_PAGES; page++) {
            int current = page;
            ProductPage result = productClient.get()
                    .uri(uri -> uri.path("/api/products")
                            .queryParam("category", category)
                            .queryParam("subType", subType)
                            .queryParam("sort", "latest")
                            .queryParam("page", current)
                            .build())
                    .retrieve()
                    .body(ProductPage.class);
            if (result == null || result.items() == null || result.items().isEmpty()) {
                break;
            }
            for (ProductItem item : result.items()) {
                if (item.soldOut()) {
                    continue;
                }
                ProductDetail detail = productClient.get().uri("/api/products/{id}", item.id())
                        .retrieve().body(ProductDetail.class);
                if (detail == null || detail.sizeChart() == null || detail.sizeChart().sizes() == null) {
                    continue;
                }
                OptionalLong variant = pickSize(detail.sizeChart().sizes(), labels);
                if (variant.isEmpty()) {
                    continue;
                }
                if (fit.equals(detail.fit())) {
                    return variant;
                }
                if (otherFit.isEmpty()) {
                    otherFit = variant;
                }
            }
            if (current >= result.totalPages()) {
                break;
            }
        }
        if (otherFit.isPresent()) {
            log.info("{} {} 핏 상품이 없어 같은 세부 유형의 다른 핏 상품을 씁니다", subType, fit);
        }
        return otherFit;
    }

    /** labels 순서대로 처음 맞는 사이즈. 없으면 가운데 사이즈. */
    static OptionalLong pickSize(List<Size> sizes, List<String> labels) {
        if (sizes.isEmpty()) {
            return OptionalLong.empty();
        }
        for (String label : labels) {
            for (Size size : sizes) {
                if (label.equals(size.label())) {
                    return OptionalLong.of(size.variantId());
                }
            }
        }
        return OptionalLong.of(sizes.get(sizes.size() / 2).variantId());
    }
}
