package com.fitory.ranking.application;

import com.fitory.ranking.application.product.ProductCard;
import com.fitory.ranking.domain.Category;
import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.ProductStatRepository;
import com.fitory.ranking.domain.SubTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** 베스트(설계서 5.1). 최근 30일 판매량 내림차순, 같으면 번호순. */
@Service
public class BestService {

    private final ProductStatRepository stats;
    private final ProductCards cards;
    private final RankingProperties props;

    public BestService(ProductStatRepository stats, ProductCards cards, RankingProperties props) {
        this.stats = stats;
        this.cards = cards;
        this.props = props;
    }

    /** 조건은 모두 문자열로 받아 여기서 검사한다. 무엇이 틀렸는지 공통 오류 형식으로 안내하기 위해서다. */
    public BestPageView page(String category, String subType, String page) {
        Category c = parseCategory(category);
        String s = parseSubType(subType, c);
        int p = parsePage(page);
        stats.baseline().orElseThrow(() -> new ApiException(ErrorCode.RANKING_NOT_READY));

        int size = props.best().pageSize();
        long total = Math.min(stats.count(c, s), (long) size * props.best().maxPages());
        int totalPages = (int) ((total + size - 1) / size);
        if (p > totalPages) {
            return new BestPageView(List.of(), p, totalPages);
        }
        long offset = (long) (p - 1) * size;
        List<ProductStat> rows = stats.findBySales(c, s, size, offset);
        Map<Long, ProductCard> found = cards.fetch(rows.stream().map(ProductStat::productId).toList());

        // 동기화 사이에 판매가 멈춘 상품은 빼고, 순위 번호는 다시 매기지 않는다
        List<BestItemView> items = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            ProductStat row = rows.get(i);
            ProductCard card = found.get(row.productId());
            if (card != null) {
                items.add(new BestItemView((int) offset + i + 1, card, row.averageRating(), row.reviewCount()));
            }
        }
        return new BestPageView(items, p, totalPages);
    }

    private static Category parseCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        return Category.from(category)
                .orElseThrow(() -> invalid("category", "카테고리는 TOP, OUTER, BOTTOM 중 하나여야 합니다."));
    }

    private static String parseSubType(String subType, Category category) {
        if (subType == null || subType.isBlank()) {
            return null;
        }
        return SubTypes.of(subType)
                .filter(s -> category == null || s.category() == category)
                .map(SubTypes.SubType::code)
                .orElseThrow(() -> invalid("subType", "카테고리에 없는 세부 유형입니다."));
    }

    private int parsePage(String page) {
        if (page == null) {
            return 1;
        }
        int max = props.best().maxPages();
        if (!page.matches("\\d{1,9}") || Integer.parseInt(page) < 1 || Integer.parseInt(page) > max) {
            throw invalid("page", "페이지는 1 이상 " + max + " 이하여야 합니다.");
        }
        return Integer.parseInt(page);
    }

    private static ApiException invalid(String field, String message) {
        return ApiException.field(ErrorCode.INVALID_INPUT, field, message);
    }
}
