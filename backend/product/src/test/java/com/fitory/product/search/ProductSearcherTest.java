package com.fitory.product.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.Category;
import com.fitory.product.domain.ProductFilter;
import com.fitory.product.domain.ProductListItem;
import com.fitory.product.domain.ProductQueryRepository;
import com.fitory.product.domain.ProductSort;
import com.fitory.product.domain.RatingBaseline;
import com.fitory.product.domain.SearchQuery;
import com.fitory.product.search.ProductSearcher.SearchPage;
import com.fitory.product.support.OpenSearchIntegrationTest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

class ProductSearcherTest extends OpenSearchIntegrationTest {

    @Autowired
    ProductSearcher searcher;

    @Autowired
    IndexRebuilder rebuilder;

    @Autowired
    ProductQueryRepository postgres;

    @Autowired
    Clock clock;

    @Test
    void 붙여_쓴_검색어와_띄어_쓴_검색어의_결과가_같다() {
        long brand = brand("노던");
        long spaced = shirt(brand, "린넨 셔츠", 1);
        long joined = shirt(brand, "린넨셔츠", 2);
        shirt(brand, "코튼 셔츠", 3);
        rebuilder.rebuild();

        assertThat(ids("린넨셔츠")).containsExactly(joined, spaced);
        assertThat(ids("린넨 셔츠")).containsExactly(joined, spaced);
    }

    @Test
    void 모든_단어가_맞아야_하고_속성으로도_찾는다() {
        long brand = brand("노던");
        long blouse = shirt(brand, "썸머 블라우스", 1);
        material(blouse, "LINEN", 100);
        shirt(brand, "코튼 블라우스", 2);
        long slacks = product(brand, "BOTTOM", "SLACKS", "린넨 슬랙스", 50000, 0, "ON_SALE", day(3));
        rebuilder.rebuild();

        // 썸머 블라우스는 소재(린넨)와 세부 유형(셔츠)으로만 맞는다
        assertThat(ids("린넨 셔츠")).containsExactly(blouse);
        assertThat(ids("노던 슬랙스")).containsExactly(slacks);
    }

    @Test
    void 상품명에_맞은_상품이_속성만_맞은_상품보다_위다() {
        long brand = brand("노던");
        long named = shirt(brand, "린넨 셔츠", 1);
        long attributeOnly = shirt(brand, "썸머 블라우스", 2);
        material(attributeOnly, "LINEN", 100);
        for (int i = 3; i <= 6; i++) {
            product(brand, "BOTTOM", "DENIM", "데님 팬츠", 50000, 0, "ON_SALE", day(i));
        }
        rebuilder.rebuild();

        for (String text : List.of("린넨", "셔츠", "린넨 셔츠", "린넨셔츠")) {
            assertThat(ids(text)).as(text).containsExactly(named, attributeOnly);
        }
    }

    @Test
    void 속성에만_있는_단어는_단어_수와_상관없이_최신순이다() {
        long brand = brand("노던");
        long fallOnly = shirt(brand, "옛 셔츠", 1);
        season(fallOnly, "FALL");
        long allSeasons = shirt(brand, "새 셔츠", 2);
        List.of("SPRING", "SUMMER", "FALL", "WINTER").forEach(season -> season(allSeasons, season));
        shirt(brand, "계절 없는 셔츠", 3);
        rebuilder.rebuild();

        assertThat(ids("가을")).containsExactly(allSeasons, fallOnly);
    }

    @Test
    void 카테고리_세부_유형_브랜드로_거르고_판매_중지_상품은_뺀다() {
        long northern = brand("노던");
        long other = brand("다른");
        long shirt = shirt(northern, "린넨 셔츠", 1);
        long knit = product(northern, "TOP", "KNIT", "린넨 니트", 50000, 0, "ON_SALE", day(2));
        long slacks = product(northern, "BOTTOM", "SLACKS", "린넨 슬랙스", 50000, 0, "ON_SALE", day(3));
        long otherShirt = shirt(other, "린넨 셔츠", 4);
        product(northern, "TOP", "SHIRT", "린넨 셔츠", 50000, 0, "STOPPED", day(5));
        rebuilder.rebuild();

        assertThat(latest(null, null, null)).isEqualTo(new SearchPage(4, List.of(otherShirt, slacks, knit, shirt)));
        assertThat(latest(Category.TOP, null, null).ids()).containsExactly(otherShirt, knit, shirt);
        assertThat(latest(Category.TOP, "SHIRT", null).ids()).containsExactly(otherShirt, shirt);
        assertThat(latest(null, null, northern).ids()).containsExactly(slacks, knit, shirt);
        assertThat(latest(Category.TOP, "SHIRT", northern)).isEqualTo(new SearchPage(1, List.of(shirt)));
    }

    @ParameterizedTest
    @EnumSource(value = ProductSort.class, mode = EnumSource.Mode.EXCLUDE, names = "RELEVANCE")
    void 관련도순을_뺀_정렬_일곱_가지가_PostgreSQL과_같은_순서다(ProductSort sort) {
        long brand = brand("노던");
        LocalDate today = BusinessTime.today(clock);
        // 정가, 할인율, 만든 날, 찜, 30일 판매량, 후기 수, 별점 합. 정렬마다 값이 같은 상품이 있다
        int[][] rows = {
                {50000, 0, 1, 3, 0, 0, 0},
                {50000, 0, 1, 3, 5, 1, 5},
                {60000, 10, 2, 0, 5, 5, 21},   // 평균 4.2
                {54000, 0, 3, 7, 1, 10, 42},   // 평균 4.2
                {40000, 30, 3, 7, 0, 0, 0},
                {40000, 30, 4, 0, 9, 2, 3},
                {28000, 0, 5, 1, 2, 30, 144},
                {90000, 50, 5, 3, 2, 3, 12}};
        for (int[] r : rows) {
            long id = product(brand, "TOP", "SHIRT", "린넨 셔츠", r[0], r[1], "ON_SALE", day(r[2]));
            long variant = variant(id, "M", 1, 10, Map.of());
            jdbc.sql("UPDATE products SET wish_count = ? WHERE id = ?").params(r[3], id).update();
            if (r[4] > 0) {
                sales(variant, today.toString(), r[4]);
            }
            sales(variant, today.minusDays(30).toString(), 10 * (int) id); // 기간 밖이라 세지 않는다
            if (r[5] > 0) {
                reviewStats(id, r[5], r[6]);
            }
        }
        rebuilder.rebuild();
        ProductFilter filter = filter("린넨 셔츠", null, null, null);

        for (RatingBaseline baseline : baselines()) {
            List<Long> expected = postgres.findPage(filter, sort, baseline, 20, 0).stream()
                    .map(ProductListItem::id).toList();
            assertThat(expected).hasSize(rows.length);
            assertThat(searcher.search(filter, sort, baseline, 20, 0)).as(baseline.toString())
                    .isEqualTo(new SearchPage(rows.length, expected));
        }
    }

    /** 평균이 C와 같은 상품과 후기 없는 상품은 보정 평점이 같다. m을 바꿔 가며 나눗셈의 끝자리까지 같은지 본다. */
    private static List<RatingBaseline> baselines() {
        List<RatingBaseline> baselines = new ArrayList<>(List.of(RatingBaseline.DEFAULT));
        for (int m = 1; m <= 10; m++) {
            baselines.add(new RatingBaseline(new BigDecimal("4.20"), m));
        }
        return baselines;
    }

    @ParameterizedTest
    @EnumSource(ProductSort.class)
    void 페이지를_나눠도_겹치거나_빠지지_않는다(ProductSort sort) {
        long brand = brand("노던");
        List<Long> all = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            all.add(shirt(brand, "린넨 셔츠", 1)); // 정렬 값이 모두 같다
        }
        rebuilder.rebuild();
        ProductFilter filter = filter("린넨 셔츠", null, null, null);

        List<Long> read = new ArrayList<>();
        for (int offset = 0; offset < 6; offset += 2) {
            SearchPage page = searcher.search(filter, sort, RatingBaseline.DEFAULT, 2, offset);
            assertThat(page.total()).isEqualTo(5);
            read.addAll(page.ids());
        }

        assertThat(read).containsExactlyInAnyOrderElementsOf(all);
        assertThat(searcher.search(filter, sort, RatingBaseline.DEFAULT, 2, 6)).isEqualTo(new SearchPage(5, List.of()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"에서", "\"셔츠", "셔츠*", "셔츠:", "a\\b"})
    void 조사나_기호가_섞여도_오류가_아니다(String text) {
        long shirt = shirt(brand("노던"), "린넨 셔츠", 1);
        rebuilder.rebuild();

        // 기호는 버리고 글자로만 찾는다. "에서"는 nori가 모두 버려 찾을 말이 남지 않는다
        assertThat(ids(text)).isEqualTo(text.contains("셔츠") ? List.of(shirt) : List.of());
    }

    private long shirt(long brandId, String name, int day) {
        return product(brandId, "TOP", "SHIRT", name, 50000, 0, "ON_SALE", day(day));
    }

    private static String day(int day) {
        return "2026-01-%02dT00:00:00Z".formatted(day);
    }

    private static ProductFilter filter(String text, Category category, String subType, Long brandId) {
        return new ProductFilter(category, subType, brandId, SearchQuery.toTsQuery(text).orElseThrow(), text);
    }

    private List<Long> ids(String text) {
        SearchPage page = searcher.search(filter(text, null, null, null), ProductSort.RELEVANCE,
                RatingBaseline.DEFAULT, 20, 0);
        assertThat(page.total()).isEqualTo(page.ids().size());
        return page.ids();
    }

    private SearchPage latest(Category category, String subType, Long brandId) {
        return searcher.search(filter("린넨", category, subType, brandId), ProductSort.LATEST,
                RatingBaseline.DEFAULT, 20, 0);
    }
}
