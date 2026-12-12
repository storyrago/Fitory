package com.fitory.product.seed;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.ImageDraft;
import com.fitory.product.domain.ProductDraft;
import com.fitory.product.domain.VariantDraft;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 개발 환경에서 DB가 비어 있을 때 가상 브랜드와 상품을 만든다.
 * 4단계가 끝나면 DB 덤프와 이미지 파일로 대체하고 seed 패키지를 삭제한다.
 */
@Component
@Profile("dev")
@Order(1)
public class ProductSeeder implements ApplicationRunner {

    private static final int CHUNK = 500;

    private final JdbcTemplate jdbc;
    private final CodeTable codes;
    private final SeedProperties props;

    public ProductSeeder(JdbcTemplate jdbc, CodeTable codes, SeedProperties props) {
        this.jdbc = jdbc;
        this.codes = codes;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Long existing = jdbc.queryForObject("SELECT count(*) FROM brands", Long.class);
        if (existing != null && existing > 0) {
            return;
        }
        SeedGenerator generator = new SeedGenerator(codes, props.randomSeed(), props.brandCount(), props.productCount());
        SvgImageWriter images = new SvgImageWriter(props.imageDir(), props.writeImages());

        List<Object[]> brandRows = new ArrayList<>();
        for (SeedGenerator.Brand brand : generator.brands()) {
            brandRows.add(new Object[] {brand.id(), brand.name(), brand.description(), brand.logoImage()});
            images.write(brand.logoImage(), brand.name(), "#333333");
        }
        jdbc.batchUpdate("INSERT INTO brands (id, name, description, logo_image) VALUES (?, ?, ?, ?)", brandRows);

        long variantId = 0;
        for (long from = 1; from <= props.productCount(); from += CHUNK) {
            long to = Math.min(from + CHUNK - 1, props.productCount());
            List<Object[]> productRows = new ArrayList<>();
            List<Object[]> imageRows = new ArrayList<>();
            List<Object[]> variantRows = new ArrayList<>();
            List<Object[]> measurementRows = new ArrayList<>();
            List<Object[]> stockRows = new ArrayList<>();

            for (long id = from; id <= to; id++) {
                ProductDraft draft = generator.product(id);
                List<String> violations = draft.violations(codes);
                if (!violations.isEmpty()) {
                    throw new IllegalStateException("시드 상품 " + id + "이 규칙을 어겼습니다: " + violations);
                }
                productRows.add(new Object[] {id, draft.brandId(), draft.category().name(), draft.subType(),
                        draft.fit().name(), nameOrNull(draft.shoulderType()), nameOrNull(draft.silhouette()),
                        draft.name(), draft.description(), draft.listPrice(), draft.discountRate(),
                        draft.status().name(), draft.createdAt().atOffset(ZoneOffset.UTC)});
                for (ImageDraft image : draft.images()) {
                    imageRows.add(new Object[] {id, image.type(), image.path(), image.sortOrder()});
                    images.write(image.path(), draft.name(), color(draft.category()));
                }
                for (VariantDraft variant : draft.variants()) {
                    long currentVariantId = ++variantId;
                    variantRows.add(new Object[] {currentVariantId, id, variant.sizeLabel(), variant.sortOrder()});
                    variant.measurements().forEach((item, value) ->
                            measurementRows.add(new Object[] {currentVariantId, item.name(), value}));
                    stockRows.add(new Object[] {currentVariantId, variant.quantity()});
                }
            }

            // sale_price는 넣지 않는다. DB가 계산한다
            jdbc.batchUpdate("""
                    INSERT INTO products (id, brand_id, category, sub_type, fit, shoulder_type, silhouette, name,
                                          description, list_price, discount_rate, status, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""", productRows);
            jdbc.batchUpdate("INSERT INTO product_images (product_id, type, path, sort_order) VALUES (?, ?, ?, ?)", imageRows);
            jdbc.batchUpdate("INSERT INTO product_variants (id, product_id, size_label, sort_order) VALUES (?, ?, ?, ?)", variantRows);
            jdbc.batchUpdate("INSERT INTO variant_measurements (variant_id, item, value_cm) VALUES (?, ?, ?)", measurementRows);
            jdbc.batchUpdate("INSERT INTO stocks (variant_id, quantity) VALUES (?, ?)", stockRows);
        }

        // 번호를 직접 지정해 넣었으므로 자동 번호가 그다음부터 이어지게 맞춘다
        for (String table : List.of("brands", "products", "product_variants")) {
            jdbc.queryForObject("SELECT setval(pg_get_serial_sequence('%s', 'id'), (SELECT max(id) FROM %s))"
                    .formatted(table, table), Long.class);
        }
    }

    private static String color(Category category) {
        return switch (category) {
            case TOP -> "#5b7c99";
            case OUTER -> "#7a6652";
            case BOTTOM -> "#4f6f52";
        };
    }

    /** 대상이 아닌 카테고리의 어깨 구조와 실루엣은 NULL로 넣는다. */
    private static String nameOrNull(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
