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
    record ProductDetail(long id, String fit, String silhouette, SizeChart sizeChart) {}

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
    public boolean productsReady() {
        ProductPage result = productClient.get()
                // 목록 API는 카테고리가 필수다. 시드는 한 트랜잭션이라 어느 카테고리로 봐도 같다
                .uri(uri -> uri.path("/api/products").queryParam("category", "TOP").queryParam("page", 1).build())
                .retrieve()
                .body(ProductPage.class);
        return result != null && result.items() != null && !result.items().isEmpty();
    }

    @Override
    public OptionalLong findVariant(String category, String subType, String fit, String silhouette,
                                    List<String> labels) {
        Chooser chooser = new Chooser(fit, silhouette, labels);
        pages:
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
                if (detail != null && chooser.offer(detail)) {
                    break pages;
                }
            }
            if (current >= result.totalPages()) {
                break;
            }
        }
        if (chooser.usesOtherFit()) {
            log.info("{} {} 핏 상품이 없어 같은 세부 유형의 다른 핏 상품을 씁니다", subType, fit);
        }
        return chooser.result();
    }

    /**
     * 상품을 하나씩 받아 가장 알맞은 사이즈 옵션을 기억한다. 의도한 사이즈가 없는 상품은 후보가 아니다.
     * 핏이 맞는 상품을 먼저 보고, 그 안에서는 원하는 실루엣인 상품을, 그다음으로 labels의 앞 표기가 있는 상품을 먼저 본다.
     * 실루엣은 바라는 조건일 뿐이라 맞는 상품이 없으면 다른 실루엣을 쓴다.
     */
    static final class Chooser {

        private final String fit;
        /** 원하는 실루엣. null이면 가리지 않는다. */
        private final String silhouette;
        private final List<String> labels;
        private int bestRank = Integer.MAX_VALUE;
        private OptionalLong best = OptionalLong.empty();

        Chooser(String fit, String silhouette, List<String> labels) {
            this.fit = fit;
            this.silhouette = silhouette;
            this.labels = labels;
        }

        /** 더 볼 필요가 없으면(핏과 실루엣이 맞고 첫 표기가 있는 상품) true. */
        boolean offer(ProductDetail product) {
            if (product.sizeChart() == null || product.sizeChart().sizes() == null) {
                return false;
            }
            List<Size> sizes = product.sizeChart().sizes();
            for (int i = 0; i < labels.size(); i++) {
                OptionalLong variant = pickSize(sizes, List.of(labels.get(i)));
                if (variant.isEmpty()) {
                    continue;
                }
                boolean silhouetteMatches = silhouette == null || silhouette.equals(product.silhouette());
                int rank = (fit.equals(product.fit()) ? 0 : 2 * labels.size())
                        + (silhouetteMatches ? 0 : labels.size()) + i;
                if (rank < bestRank) {
                    bestRank = rank;
                    best = variant;
                }
                break;
            }
            return bestRank == 0;
        }

        OptionalLong result() {
            return best;
        }

        boolean usesOtherFit() {
            return best.isPresent() && bestRank >= 2 * labels.size();
        }
    }

    /** labels 순서대로 처음 맞는 사이즈. 맞는 것이 없으면 빈 값이다. 다른 사이즈로 대체하지 않는다. */
    static OptionalLong pickSize(List<Size> sizes, List<String> labels) {
        for (String label : labels) {
            for (Size size : sizes) {
                if (label.equals(size.label())) {
                    return OptionalLong.of(size.variantId());
                }
            }
        }
        return OptionalLong.empty();
    }
}
