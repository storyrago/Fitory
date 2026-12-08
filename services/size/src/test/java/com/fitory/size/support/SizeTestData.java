package com.fitory.size.support;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.SubType;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.jdbc.core.simple.JdbcClient;

/** 기준 옷을 DB에 직접 넣는다. 이벤트 처리를 거치지 않고 추천·기준 옷 API만 시험할 때 쓴다. */
public final class SizeTestData {

    private static final AtomicLong ORDER_LINE = new AtomicLong(10_000);

    private SizeTestData() {}

    /**
     * 수량 1, 포함된 기준 옷. 카테고리는 세부 유형에서 정하고, 상의·아우터는 어깨 NORMAL, 바지는 실루엣 STRAIGHT.
     * 상품 번호는 900, 옵션 번호는 901. 실측은 마지막 가변 인자에 항목과 값을 번갈아 쓴다(예: CHEST, 54.0, TOTAL_LENGTH, 71.0).
     */
    public static long insertGarment(JdbcClient jdbc, long memberId, String brandName, String productName,
                                     String sizeLabel, SubType subType, String fit, Instant purchasedAt,
                                     Object... itemAndValue) {
        Category category = categoryOf(subType);
        long orderLineId = ORDER_LINE.incrementAndGet();
        long id = jdbc.sql("""
                INSERT INTO reference_garments (member_id, order_id, order_line_id, product_id, variant_id,
                                                brand_name, product_name, size_label, category, sub_type, fit,
                                                shoulder_type, silhouette, quantity, cancelled_quantity, included,
                                                purchased_at)
                VALUES (?, ?, ?, 900, 901, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, true, ?)
                RETURNING id""")
                .params(memberId, orderLineId, orderLineId, brandName, productName, sizeLabel, category.name(),
                        subType.name(), fit, category == Category.BOTTOM ? null : "NORMAL",
                        category == Category.BOTTOM ? "STRAIGHT" : null, Timestamp.from(purchasedAt))
                .query(Long.class).single();
        for (int i = 0; i < itemAndValue.length; i += 2) {
            jdbc.sql("INSERT INTO reference_garment_measurements (garment_id, item, value_cm) VALUES (?, ?, ?)")
                    .params(id, ((MeasurementItem) itemAndValue[i]).name(), itemAndValue[i + 1])
                    .update();
        }
        return id;
    }

    public static void exclude(JdbcClient jdbc, long garmentId) {
        jdbc.sql("UPDATE reference_garments SET included = false WHERE id = ?").param(garmentId).update();
    }

    /** 주문 수량을 모두 취소한 것처럼 만든다. */
    public static void cancelAll(JdbcClient jdbc, long garmentId) {
        jdbc.sql("UPDATE reference_garments SET cancelled_quantity = quantity WHERE id = ?").param(garmentId).update();
    }

    public static void insertUsualSize(JdbcClient jdbc, long memberId, String topLabel, String bottomInch) {
        jdbc.sql("""
                INSERT INTO member_size_profiles (member_id, top_system, top_label, bottom_system, bottom_label,
                                                  usual_fit, updated_at)
                VALUES (?, ?, ?, ?, ?, NULL, now())""")
                .params(memberId, topLabel == null ? null : "KR_TOP_LETTER", topLabel,
                        bottomInch == null ? null : "KR_BOTTOM_INCH", bottomInch)
                .update();
    }

    private static Category categoryOf(SubType subType) {
        return switch (subType) {
            case SHORT_SLEEVE_TEE, LONG_SLEEVE_TEE, SHIRT, SWEATSHIRT, HOODIE, KNIT -> Category.TOP;
            case JACKET, COAT, PADDING, JUMPER, CARDIGAN, VEST -> Category.OUTER;
            case DENIM, SLACKS, COTTON_PANTS, TRAINING_PANTS, SHORTS -> Category.BOTTOM;
        };
    }
}
