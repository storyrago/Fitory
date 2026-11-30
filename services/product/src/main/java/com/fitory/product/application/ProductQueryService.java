package com.fitory.product.application;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.ProductQueryRepository;
import com.fitory.product.domain.ProductSort;
import com.fitory.product.domain.ProductSummary;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductQueryService {

    public static final int PAGE_SIZE = 20;

    private final ProductQueryRepository products;
    private final CodeTable codes;

    public ProductQueryService(ProductQueryRepository products, CodeTable codes) {
        this.products = products;
        this.codes = codes;
    }

    public ProductListResult list(String category, String subType, String sort, String page) {
        Category c = Category.from(category)
                .orElseThrow(() -> invalid("category", "카테고리는 TOP, OUTER, BOTTOM 중 하나여야 합니다."));
        if (subType != null && !codes.isPair(subType, c)) {
            throw invalid("subType", "카테고리에 없는 세부 유형입니다.");
        }
        ProductSort s = sort == null ? ProductSort.LATEST
                : ProductSort.fromParam(sort).orElseThrow(() -> invalid("sort", "지원하지 않는 정렬입니다."));
        int p = parsePage(page);

        long totalCount = products.count(c, subType);
        int totalPages = (int) ((totalCount + PAGE_SIZE - 1) / PAGE_SIZE);
        List<ProductSummary> items = p > totalPages
                ? List.of()
                : products.findPage(c, subType, s, PAGE_SIZE, (long) (p - 1) * PAGE_SIZE);
        return new ProductListResult(items, totalCount, totalPages, p);
    }

    private static int parsePage(String page) {
        if (page == null) {
            return 1;
        }
        if (!page.matches("\\d{1,9}") || Integer.parseInt(page) < 1) {
            throw invalid("page", "페이지는 1 이상의 정수여야 합니다.");
        }
        return Integer.parseInt(page);
    }

    private static ApiException invalid(String field, String message) {
        return ApiException.field(ErrorCode.INVALID_INPUT, field, message);
    }
}
