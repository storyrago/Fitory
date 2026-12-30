package com.fitory.product.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ProductDocumentReaderTest extends IntegrationTest {

    private static final String CREATED = "2026-01-01T00:00:00Z";

    @Autowired
    ProductDocumentReader reader;

    @Test
    void 상품을_문서로_바꾼다() {
        long brand = brand("노던 웍스");
        long id = product(brand, "TOP", "SHIRT", "린넨셔츠", 50000, 10, "ON_SALE", CREATED);
        material(id, "LINEN", 100);
        season(id, "SUMMER");
        reviewStats(id, 3, 13);
        jdbc.sql("UPDATE products SET wish_count = 7 WHERE id = ?").param(id).update();

        ProductDocument d = reader.findByIds(List.of(id)).getFirst();

        assertThat(d.productId()).isEqualTo(id);
        assertThat(d.nameBrand()).isEqualTo("린넨셔츠 노던 웍스");
        assertThat(d.words().split(" ")).containsExactlyInAnyOrder("셔츠", "남방", "레귤러", "린넨", "리넨", "여름");
        assertThat(List.of(d.status(), d.category(), d.subType())).containsExactly("ON_SALE", "TOP", "SHIRT");
        assertThat(d.brandId()).isEqualTo(brand);
        assertThat(d.createdAt()).isEqualTo(Instant.parse(CREATED).toEpochMilli());
        assertThat(List.of(d.salePrice(), d.discountRate(), d.ratingSum(), d.reviewCount()))
                .containsExactly(45000, 10, 13, 3);
        assertThat(d.wishCount()).isEqualTo(7);
    }

    @Test
    void 하의는_하의_핏_이름을_쓰고_두께도_넣는다() {
        long id = product(brand("노던"), "BOTTOM", "SLACKS", "바지", 50000, 0, "ON_SALE", CREATED);
        jdbc.sql("UPDATE products SET thickness = 'THIN' WHERE id = ?").param(id).update();

        ProductDocument d = reader.findByIds(List.of(id)).getFirst();

        assertThat(d.words().split(" ")).containsExactlyInAnyOrder("슬랙스", "레귤러", "스트레이트", "얇은", "얇음");
    }

    @Test
    void 판매량은_오늘을_포함한_30일만_더한다() {
        long id = product(brand("노던"), "TOP", "SHIRT", "셔츠", 50000, 0, "ON_SALE", CREATED);
        long m = variant(id, "M", 1, 10, Map.of());
        long l = variant(id, "L", 2, 10, Map.of());
        // UTC로는 12월 30일이지만 서울은 12월 31일이다
        Clock clock = Clock.fixed(Instant.parse("2026-12-30T15:30:00Z"), ZoneOffset.UTC);
        sales(m, "2026-12-31", 2);
        sales(l, "2026-12-02", 3);
        sales(m, "2026-12-01", 5);

        ProductDocument d = new ProductDocumentReader(jdbc, clock).findByIds(List.of(id)).getFirst();

        assertThat(d.sales30d()).isEqualTo(5);
    }

    @Test
    void 후기와_판매가_없으면_0이고_판매_중지_상품도_읽는다() {
        long id = product(brand("노던"), "TOP", "SHIRT", "셔츠", 50000, 0, "STOPPED", CREATED);

        ProductDocument d = reader.findByIds(List.of(id)).getFirst();

        assertThat(d.status()).isEqualTo("STOPPED");
        assertThat(List.of(d.sales30d(), d.ratingSum(), d.reviewCount(), d.wishCount())).containsOnly(0);
    }

    @Test
    void 없는_번호는_빼고_빈_목록이면_빈_결과다() {
        long id = product(brand("노던"), "TOP", "SHIRT", "셔츠", 50000, 0, "ON_SALE", CREATED);

        assertThat(reader.findByIds(List.of(id, id + 1))).extracting(ProductDocument::productId).containsExactly(id);
        assertThat(reader.findByIds(List.of())).isEmpty();
    }

    @Test
    void findAfter는_번호순으로_나누어_읽는다() {
        long brand = brand("노던");
        long first = product(brand, "TOP", "SHIRT", "셔츠1", 50000, 0, "ON_SALE", CREATED);
        long second = product(brand, "TOP", "SHIRT", "셔츠2", 50000, 0, "ON_SALE", CREATED);
        long third = product(brand, "TOP", "SHIRT", "셔츠3", 50000, 0, "ON_SALE", CREATED);

        assertThat(reader.findAfter(0, 2)).extracting(ProductDocument::productId).containsExactly(first, second);
        assertThat(reader.findAfter(second, 2)).extracting(ProductDocument::productId).containsExactly(third);
        assertThat(reader.findAfter(third, 2)).isEmpty();
    }
}
