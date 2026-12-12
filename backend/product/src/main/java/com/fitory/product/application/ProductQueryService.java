package com.fitory.product.application;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.Product;
import com.fitory.product.domain.ProductMaterial;
import com.fitory.product.domain.ProductQueryRepository;
import com.fitory.product.domain.ProductRepository;
import com.fitory.product.domain.ProductSort;
import com.fitory.product.domain.ProductSummary;
import com.fitory.product.domain.ProductVariant;
import com.fitory.product.domain.Season;
import com.fitory.product.domain.StockRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductQueryService {

    public static final int PAGE_SIZE = 20;

    private final ProductQueryRepository listQuery;
    private final ProductRepository products;
    private final StockRepository stocks;
    private final CodeTable codes;

    public ProductQueryService(ProductQueryRepository listQuery, ProductRepository products,
                               StockRepository stocks, CodeTable codes) {
        this.listQuery = listQuery;
        this.products = products;
        this.stocks = stocks;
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

        long totalCount = listQuery.count(c, subType);
        int totalPages = (int) ((totalCount + PAGE_SIZE - 1) / PAGE_SIZE);
        List<ProductSummary> items = p > totalPages
                ? List.of()
                : listQuery.findPage(c, subType, s, PAGE_SIZE, (long) (p - 1) * PAGE_SIZE);
        return new ProductListResult(items, totalCount, totalPages, p);
    }

    /**
     * 이 메서드 안에서 실행되는 조회는 일곱 번이다: 상품과 브랜드(조인), 이미지, 사이즈 옵션, 실측값, 재고, 혼용률, 계절.
     * 실측값은 사이즈 옵션마다 따로 읽지 않고 한 번에 묶어 읽는다(application.yml의 default_batch_fetch_size).
     */
    public ProductDetail detail(long id) {
        Product product = products.findWithBrandById(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        List<Long> variantIds = product.getVariants().stream().map(ProductVariant::getId).toList();
        Map<Long, Integer> quantities = new HashMap<>();
        stocks.findAllById(variantIds).forEach(stock -> quantities.put(stock.getVariantId(), stock.getQuantity()));

        List<ProductDetail.Image> images = product.getImages().stream()
                .map(image -> new ProductDetail.Image(image.getType(), image.getPath()))
                .toList();
        List<ProductDetail.Variant> variants = product.getVariants().stream()
                .map(variant -> new ProductDetail.Variant(variant.getId(), variant.getSizeLabel(),
                        quantities.getOrDefault(variant.getId(), 0), Map.copyOf(variant.getMeasurements())))
                .toList();

        // 비율이 큰 섬유부터, 같으면 선언 순서. 계절은 봄·여름·가을·겨울 순서
        List<ProductDetail.Material> materials = product.getMaterials().stream()
                .sorted(Comparator.comparingInt(ProductMaterial::getPercent).reversed()
                        .thenComparing(ProductMaterial::getFiber))
                .map(m -> new ProductDetail.Material(m.getFiber(), m.getPercent()))
                .toList();
        List<Season> seasons = product.getSeasons().stream().sorted().toList();

        return new ProductDetail(product.getId(), product.getName(), product.getDescription(),
                product.getCategory(), product.getSubType(), product.getFit(), product.getSilhouette(),
                product.getListPrice(), product.getDiscountRate(), product.getSalePrice(), product.getStatus(),
                product.getBrand().getId(), product.getBrand().getName(), images, variants,
                product.getThickness(), product.getSheerness(), product.getStretch(), product.getHasLining(),
                materials, seasons);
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
