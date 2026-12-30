package com.fitory.product.application;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.Product;
import com.fitory.product.domain.ProductFilter;
import com.fitory.product.domain.ProductListItem;
import com.fitory.product.domain.ProductMaterial;
import com.fitory.product.domain.ProductQueryRepository;
import com.fitory.product.domain.ProductRepository;
import com.fitory.product.domain.ProductSort;
import com.fitory.product.domain.ProductVariant;
import com.fitory.product.domain.RatingBaseline;
import com.fitory.product.domain.SearchQuery;
import com.fitory.product.domain.Season;
import com.fitory.product.domain.StockRepository;
import com.fitory.product.search.ProductSearcher;
import com.fitory.product.search.ProductSearcher.SearchPage;
import com.fitory.product.search.SearchUnavailableException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductQueryService {

    private static final Logger log = LoggerFactory.getLogger(ProductQueryService.class);

    public static final int PAGE_SIZE = 20;
    /** 검색 결과를 넘길 수 있는 페이지. OpenSearch가 앞의 1만 개까지만 준다. 검색어 없는 목록에는 두지 않는다. */
    public static final int MAX_SEARCH_PAGES = 500;

    private final ProductQueryRepository listQuery;
    private final ProductRepository products;
    private final StockRepository stocks;
    private final CodeTable codes;
    private final RatingBaselineService baselines;
    private final WishService wishes;
    private final ProductSearcher searcher;

    public ProductQueryService(ProductQueryRepository listQuery, ProductRepository products,
                               StockRepository stocks, CodeTable codes, RatingBaselineService baselines,
                               WishService wishes, ProductSearcher searcher) {
        this.listQuery = listQuery;
        this.products = products;
        this.stocks = stocks;
        this.codes = codes;
        this.baselines = baselines;
        this.wishes = wishes;
        this.searcher = searcher;
    }

    /**
     * 트랜잭션 없이 돈다. OpenSearch를 기다리는 동안 DB 연결을 잡고 있으면, OpenSearch가 느릴 때 연결이 모자라
     * 찜과 재고 차감까지 멈춘다. 그래서 OpenSearch를 부르기 전에 이 메서드에서 직접 DB를 읽지 않는다.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ProductListResult list(Long memberId, String category, String subType, String brandId, String q,
                                  String sort, String page) {
        String query = searchQuery(q);
        Long brand = parseBrandId(brandId);
        // 검색어나 브랜드가 있으면 카테고리를 생략할 수 있다
        Category c = parseCategory(category, query != null || brand != null);
        if (subType != null && (c == null || !codes.isPair(subType, c))) {
            throw invalid("subType", "카테고리에 없는 세부 유형입니다.");
        }
        ProductSort s = parseSort(sort, query != null);
        int p = parsePage(page);

        ProductFilter filter = new ProductFilter(c, subType, brand, query, query == null ? null : q.strip());
        RatingBaseline baseline = s == ProductSort.RATING_DESC ? baselines.current() : RatingBaseline.DEFAULT;
        long offset = (long) (p - 1) * PAGE_SIZE;
        if (filter.hasQuery() && p <= MAX_SEARCH_PAGES) {
            Optional<SearchPage> found = searchOpenSearch(filter, s, baseline, offset);
            if (found.isPresent()) {
                long total = found.get().total();
                List<ProductListItem> cards = listQuery.findCards(found.get().ids());
                return new ProductListResult(markWished(memberId, cards), total, totalPages(filter, total), p);
            }
        }
        long totalCount = listQuery.count(filter);
        int totalPages = totalPages(filter, totalCount);
        List<ProductListItem> items = p > totalPages
                ? List.of()
                : listQuery.findPage(filter, s, baseline, PAGE_SIZE, offset);
        return new ProductListResult(markWished(memberId, items), totalCount, totalPages, p);
    }

    /** OpenSearch를 쓸 수 없으면 빈 값. 그때는 PostgreSQL로 찾는다. */
    private Optional<SearchPage> searchOpenSearch(ProductFilter filter, ProductSort sort, RatingBaseline baseline,
                                                  long offset) {
        try {
            return Optional.of(searcher.search(filter, sort, baseline, PAGE_SIZE, offset));
        } catch (SearchUnavailableException | IllegalStateException e) {
            // IllegalStateException은 OpenSearch가 요청을 거절한 것이다(그 밖의 4xx)
            log.warn("OpenSearch로 찾지 못해 PostgreSQL로 찾습니다: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private static int totalPages(ProductFilter filter, long totalCount) {
        long pages = (totalCount + PAGE_SIZE - 1) / PAGE_SIZE;
        return (int) (filter.hasQuery() ? Math.min(pages, MAX_SEARCH_PAGES) : pages);
    }

    /** 회원이 찜한 상품만 wished를 true로 바꾼다. 비로그인이면 그대로 둔다. */
    private List<ProductListItem> markWished(Long memberId, List<ProductListItem> items) {
        Set<Long> wished = wishes.wishedAmong(memberId, items.stream().map(ProductListItem::id).toList());
        if (wished.isEmpty()) {
            return items;
        }
        return items.stream().map(item -> item.withWished(wished.contains(item.id()))).toList();
    }

    /** 내 찜 목록. 최근 찜한 순, 한 페이지 20개. 판매가 멈춘 상품도 넣는다. */
    public ProductListResult myWishes(long memberId, String page) {
        int p = parsePage(page);
        long totalCount = listQuery.countWishes(memberId);
        int totalPages = (int) ((totalCount + PAGE_SIZE - 1) / PAGE_SIZE);
        List<ProductListItem> items = p > totalPages
                ? List.of()
                : listQuery.findWishes(memberId, PAGE_SIZE, (long) (p - 1) * PAGE_SIZE);
        return new ProductListResult(items, totalCount, totalPages, p);
    }

    /**
     * 이 메서드 안에서 실행되는 조회는 여덟 번이다: 상품과 브랜드(조인), 이미지, 사이즈 옵션, 실측값, 재고, 혼용률, 계절, 찜.
     * 실측값은 사이즈 옵션마다 따로 읽지 않고 한 번에 묶어 읽는다(application.yml의 default_batch_fetch_size).
     */
    public ProductDetail detail(long id, Long memberId) {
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

        WishView wish = wishes.state(memberId, product.getId());
        return new ProductDetail(product.getId(), product.getName(), product.getDescription(),
                product.getCategory(), product.getSubType(), product.getFit(), product.getSilhouette(),
                product.getListPrice(), product.getDiscountRate(), product.getSalePrice(), product.getStatus(),
                product.getBrand().getId(), product.getBrand().getName(), images, variants,
                product.getThickness(), product.getSheerness(), product.getStretch(), product.getHasLining(),
                materials, seasons, wish.wishCount(), wish.wished());
    }

    private static String searchQuery(String q) {
        try {
            return SearchQuery.toTsQuery(q).orElse(null);
        } catch (IllegalArgumentException e) {
            throw invalid("q", e.getMessage());
        }
    }

    private static Long parseBrandId(String brandId) {
        if (brandId == null) {
            return null;
        }
        if (!brandId.matches("\\d{1,18}")) {
            throw invalid("brandId", "브랜드 번호는 숫자여야 합니다.");
        }
        return Long.parseLong(brandId);
    }

    private static Category parseCategory(String category, boolean optional) {
        if (category == null && optional) {
            return null;
        }
        return Category.from(category)
                .orElseThrow(() -> invalid("category", "카테고리는 TOP, OUTER, BOTTOM 중 하나여야 합니다."));
    }

    /** 정렬을 주지 않으면 검색할 때는 관련도순, 아니면 최신순이다. */
    private static ProductSort parseSort(String sort, boolean searching) {
        if (sort == null) {
            return searching ? ProductSort.RELEVANCE : ProductSort.LATEST;
        }
        ProductSort s = ProductSort.fromParam(sort).orElseThrow(() -> invalid("sort", "지원하지 않는 정렬입니다."));
        if (s == ProductSort.RELEVANCE && !searching) {
            throw invalid("sort", "관련도순은 검색어가 있을 때만 쓸 수 있습니다.");
        }
        return s;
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
