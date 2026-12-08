package com.fitory.product.seed;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.Fit;
import com.fitory.product.domain.ImageDraft;
import com.fitory.product.domain.MeasurementItem;
import com.fitory.product.domain.ProductDraft;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.ShoulderType;
import com.fitory.product.domain.Silhouette;
import com.fitory.product.domain.SubType;
import com.fitory.product.domain.VariantDraft;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 가상 브랜드와 상품을 만든다. 상품마다 (기준값, 상품 번호)로 난수를 새로 시작하므로
 * 같은 설정이면 언제 어떤 순서로 만들어도 같은 상품이 나온다.
 */
public class SeedGenerator {

    public record Brand(long id, String name, String description, String logoImage) {}

    static final int STOPPED_EVERY = 40;
    static final int SOLD_OUT_EVERY = 25;

    private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final String[] BRAND_PREFIX =
            {"노던", "어반", "모노", "블루", "그레이", "올리브", "코튼", "웨이브", "포레스트", "선데이"};
    private static final String[] BRAND_SUFFIX = {"웍스", "스튜디오", "랩"};
    private static final String[] ADJECTIVES =
            {"에센셜", "클래식", "데일리", "릴렉스", "빈티지", "모던", "시그니처", "소프트", "헤비", "라이트"};
    private static final String[] ALPHA = {"XS", "S", "M", "L", "XL", "XXL"};
    private static final String[] NUMERIC = {"85", "90", "95", "100", "105", "110"};
    private static final String[] INCH = {"26", "28", "30", "32", "34", "36"};
    /** 사이즈 목록에서 기준이 되는 칸(M, 95, 30). 기준 실측값은 이 사이즈의 값이다. */
    private static final int BASE_SIZE_INDEX = 2;
    /**
     * 핏이 넓을수록 넓어지는 간격은 이 칸(L, 100, 32)을 중심으로 벌어진다. 그래서 이 사이즈에서는 핏 사이의 차이가
     * fitOffset 값 그대로이고, 작은 사이즈에서는 조금 줄고 큰 사이즈에서는 조금 는다.
     */
    private static final int FIT_ANCHOR_INDEX = 3;

    /**
     * 세부 유형별 레귤러 핏·일반 어깨·스트레이트의 기준 실측값(cm). 순서는 코드 테이블의 필수 실측 항목 순서와 같다.
     * 사이즈 추천(설계서 6.3)이 세부 유형이 다른 옷을 같은 자로 비교하므로 시연 데이터도 그 규칙에 맞춘다.
     * 앞이 막힌 상의(반팔티, 긴팔티, 맨투맨, 후드, 니트)는 L 사이즈 가슴이 56 안팎으로 거의 같고, 셔츠는 그보다 6cm 크다.
     * 어깨는 일반 어깨 기준이라 세부 유형이 달라도 비슷하다. 실제 옷의 치수를 조사한 값이 아니다.
     */
    private static final Map<String, double[]> BASE = Map.ofEntries(
            Map.entry("SHORT_SLEEVE_TEE", new double[] {70, 48, 53, 22}),
            Map.entry("LONG_SLEEVE_TEE", new double[] {70, 47, 53, 61}),
            Map.entry("SHIRT", new double[] {74, 47, 59.5, 61}),
            Map.entry("SWEATSHIRT", new double[] {68, 49, 53, 60}),
            Map.entry("HOODIE", new double[] {69, 49.5, 53, 61}),
            Map.entry("KNIT", new double[] {67, 48.5, 53, 60}),
            Map.entry("JACKET", new double[] {68, 48, 57, 62}),
            Map.entry("COAT", new double[] {105, 49, 59, 63}),
            Map.entry("PADDING", new double[] {70, 54, 65, 63}),
            Map.entry("JUMPER", new double[] {66, 53, 62, 62}),
            Map.entry("CARDIGAN", new double[] {66, 50, 56, 60}),
            Map.entry("VEST", new double[] {65, 42, 55}),
            Map.entry("DENIM", new double[] {103, 40, 52, 31, 30, 20}),
            Map.entry("SLACKS", new double[] {102, 40, 51, 31, 30, 19}),
            Map.entry("COTTON_PANTS", new double[] {102, 40, 52, 32, 30, 20}),
            // 밑단은 스트레이트 기준이다. 대부분인 조거는 silhouetteOffset이 좁힌다
            Map.entry("TRAINING_PANTS", new double[] {100, 36, 53, 32, 31, 19}),
            Map.entry("SHORTS", new double[] {48, 40, 54, 32, 30, 29}));

    /** 세부 유형별 정가 범위(천 원). */
    private static final Map<String, int[]> PRICE = Map.ofEntries(
            Map.entry("SHORT_SLEEVE_TEE", new int[] {19, 59}),
            Map.entry("LONG_SLEEVE_TEE", new int[] {25, 69}),
            Map.entry("SHIRT", new int[] {39, 99}),
            Map.entry("SWEATSHIRT", new int[] {39, 89}),
            Map.entry("HOODIE", new int[] {49, 109}),
            Map.entry("KNIT", new int[] {49, 129}),
            Map.entry("JACKET", new int[] {89, 249}),
            Map.entry("COAT", new int[] {149, 399}),
            Map.entry("PADDING", new int[] {129, 399}),
            Map.entry("JUMPER", new int[] {79, 229}),
            Map.entry("CARDIGAN", new int[] {59, 149}),
            Map.entry("VEST", new int[] {49, 129}),
            Map.entry("DENIM", new int[] {49, 129}),
            Map.entry("SLACKS", new int[] {39, 109}),
            Map.entry("COTTON_PANTS", new int[] {39, 99}),
            Map.entry("TRAINING_PANTS", new int[] {29, 79}),
            Map.entry("SHORTS", new int[] {25, 69}));

    /** 세부 유형별 가슴단면의 한 칸 간격(cm). 옷마다 사이즈가 커지는 폭이 다르다. */
    private static final Map<String, Double> CHEST_STEP = Map.ofEntries(
            Map.entry("SHORT_SLEEVE_TEE", 2.5),
            Map.entry("LONG_SLEEVE_TEE", 2.5),
            Map.entry("SHIRT", 2.0),
            Map.entry("SWEATSHIRT", 3.0),
            Map.entry("HOODIE", 3.0),
            Map.entry("KNIT", 3.0),
            Map.entry("JACKET", 2.5),
            Map.entry("COAT", 3.0),
            Map.entry("PADDING", 3.5),
            Map.entry("JUMPER", 3.0),
            Map.entry("CARDIGAN", 3.0),
            Map.entry("VEST", 2.5));

    /** 트레이닝 팬츠가 조거가 아닐 때 고르는 실루엣. */
    private static final Silhouette[] NOT_JOGGER =
            {Silhouette.STRAIGHT, Silhouette.TAPERED, Silhouette.BOOTCUT, Silhouette.BALLOON};
    /** 슬랙스와 면바지가 벌룬이 아닐 때 고르는 실루엣. */
    private static final Silhouette[] NOT_BALLOON =
            {Silhouette.STRAIGHT, Silhouette.TAPERED, Silhouette.BOOTCUT, Silhouette.JOGGER};
    /** 슬랙스와 면바지 중 벌룬의 비율(%). 정장 바지와 면바지에는 벌룬이 드물다. */
    private static final int BALLOON_PERCENT_IN_DRESS_PANTS = 8;

    private final CodeTable codes;
    private final long seed;
    private final int brandCount;
    private final long topEnd;
    private final long outerEnd;

    public SeedGenerator(CodeTable codes, long seed, int brandCount, int productCount) {
        this.codes = codes;
        this.seed = seed;
        this.brandCount = brandCount;
        this.topEnd = productCount * 250L / 600;
        this.outerEnd = topEnd + productCount * 150L / 600;
    }

    public List<Brand> brands() {
        List<Brand> brands = new ArrayList<>();
        for (int i = 0; i < brandCount; i++) {
            String name = BRAND_PREFIX[i % BRAND_PREFIX.length] + " "
                    + BRAND_SUFFIX[(i / BRAND_PREFIX.length) % BRAND_SUFFIX.length]
                    + (i >= 30 ? " " + (i / 30 + 1) : "");
            long id = i + 1;
            brands.add(new Brand(id, name, name + "의 가상 브랜드 소개입니다.", "/images/brands/" + id + ".svg"));
        }
        return brands;
    }

    public ProductDraft product(long id) {
        Random r = new Random(seed * 1_000_003L + id);
        Category category = id <= topEnd ? Category.TOP : id <= outerEnd ? Category.OUTER : Category.BOTTOM;
        List<SubType> candidates = codes.subTypesOf(category);
        SubType subType = candidates.get(r.nextInt(candidates.size()));
        Fit fit = Fit.values()[r.nextInt(Fit.values().length)];
        long brandId = 1 + r.nextInt(brandCount);

        int[] range = PRICE.get(subType.code());
        int listPrice = (range[0] + r.nextInt(range[1] - range[0] + 1)) * 1000;
        // 할인 없음 40%, 낮은 할인(5~20) 35%, 높은 할인(30~70) 25%
        int roll = r.nextInt(100);
        int discountRate = roll < 40 ? 0 : roll < 75 ? 5 + r.nextInt(16) : 30 + r.nextInt(41);
        ProductStatus status = id % STOPPED_EVERY == 0 ? ProductStatus.STOPPED : ProductStatus.ON_SALE;

        String name = "%s %s %s %05d".formatted(ADJECTIVES[r.nextInt(ADJECTIVES.length)],
                fit.displayName(category), subType.name(), id);
        String description = name + "의 가상 상세 설명입니다.";
        Instant createdAt = BASE_TIME.plus(Duration.ofMinutes(r.nextInt(300 * 24 * 60)));

        List<ImageDraft> images = List.of(
                new ImageDraft("MAIN", "/images/products/" + id + "/main.svg", 1),
                new ImageDraft("SUB", "/images/products/" + id + "/sub.svg", 2),
                new ImageDraft("DETAIL", "/images/products/" + id + "/detail.svg", 3));

        // r에서 꺼내면 뒤따르는 값이 모두 밀려 기존 상품 구성(사이즈 수, 재고)이 바뀐다. 그래서 따로 만든 난수를 쓴다
        Random shape = new Random(seed * 2_000_003L + id);
        ShoulderType shoulderType = category == Category.BOTTOM ? null : shoulderType(shape, category, fit);
        Silhouette silhouette = category == Category.BOTTOM ? silhouette(shape, subType.code()) : null;

        return new ProductDraft(brandId, category, subType.code(), fit, shoulderType, silhouette, name, description,
                listPrice, discountRate, status, createdAt, images,
                variants(r, id, category, subType.code(), fit, shoulderType, silhouette, brandBias(brandId)));
    }

    /** 상의의 세미오버는 40%, 오버는 70%가 드롭숄더다. 아우터와 슬림·레귤러 상의는 모두 일반 어깨다. */
    private static ShoulderType shoulderType(Random r, Category category, Fit fit) {
        int dropPercent = category != Category.TOP ? 0 : switch (fit) {
            case SEMI_OVER -> 40;
            case OVER -> 70;
            default -> 0;
        };
        return r.nextInt(100) < dropPercent ? ShoulderType.DROP : ShoulderType.NORMAL;
    }

    /**
     * 트레이닝 팬츠는 80%가 조거다. 슬랙스와 면바지는 벌룬이 8%이고 나머지 넷을 고르게 섞는다.
     * 그 밖의 바지는 다섯 실루엣을 고르게 섞는다.
     */
    private static Silhouette silhouette(Random r, String subType) {
        if ("TRAINING_PANTS".equals(subType)) {
            return r.nextInt(100) < 80 ? Silhouette.JOGGER : NOT_JOGGER[r.nextInt(NOT_JOGGER.length)];
        }
        if ("SLACKS".equals(subType) || "COTTON_PANTS".equals(subType)) {
            return r.nextInt(100) < BALLOON_PERCENT_IN_DRESS_PANTS
                    ? Silhouette.BALLOON : NOT_BALLOON[r.nextInt(NOT_BALLOON.length)];
        }
        Silhouette[] all = Silhouette.values();
        return all[r.nextInt(all.length)];
    }

    /** 브랜드마다 고유한 편차(cm). 같은 M이라도 브랜드에 따라 크거나 작게 나온다. */
    private int brandBias(long brandId) {
        return new Random(seed + brandId).nextInt(5) - 2;
    }

    private List<VariantDraft> variants(Random r, long id, Category category, String subType, Fit fit,
                                        ShoulderType shoulderType, Silhouette silhouette, int bias) {
        int roll = r.nextInt(100);
        String[] labels;
        int start;
        int count;
        if (category != Category.BOTTOM && roll >= 95) {
            // FREE는 옵션이 하나다. 기준 사이즈보다 한 칸 크게 만든다
            labels = new String[] {"FREE"};
            start = BASE_SIZE_INDEX + 1;
            count = 1;
        } else {
            String[] scheme = category == Category.BOTTOM ? (roll < 50 ? INCH : ALPHA) : (roll < 65 ? ALPHA : NUMERIC);
            count = 3 + r.nextInt(4);
            start = r.nextInt(scheme.length - count + 1);
            labels = new String[count];
            System.arraycopy(scheme, start, labels, 0, count);
        }

        List<MeasurementItem> items = codes.requiredItems(subType);
        double[] base = BASE.get(subType);
        List<VariantDraft> variants = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int offset = start + i - BASE_SIZE_INDEX;
            Map<MeasurementItem, BigDecimal> measurements = new EnumMap<>(MeasurementItem.class);
            for (int k = 0; k < items.size(); k++) {
                MeasurementItem item = items.get(k);
                // 레귤러 간격으로 사이즈를 옮기고, 핏이 넓혀 주는 간격은 FIT_ANCHOR_INDEX를 중심으로 더한다
                double value = base[k] + step(subType, Fit.REGULAR, item) * offset
                        + (step(subType, fit, item) - step(subType, Fit.REGULAR, item)) * (start + i - FIT_ANCHOR_INDEX)
                        + fitOffset(fit, item) + shoulderOffset(shoulderType, item) + silhouetteOffset(silhouette, item)
                        + bias * biasWeight(item);
                // 0.5cm 단위로 맞춘다
                measurements.put(item, BigDecimal.valueOf(Math.round(value * 2) / 2.0).setScale(1, RoundingMode.HALF_UP));
            }
            variants.add(new VariantDraft(labels[i], i + 1, measurements, quantity(r, id)));
        }
        return variants;
    }

    /**
     * 사이즈가 한 칸 커질 때 늘어나는 길이(cm). 가슴은 세부 유형마다 다르고, 가슴·어깨·허벅지는 핏이 넓을수록
     * 간격도 넓다. 값은 모두 0.5의 배수라 0.5 단위로 반올림한 뒤에도 이웃 사이즈의 차이가 이 값 그대로다.
     */
    static double step(String subType, Fit fit, MeasurementItem item) {
        double wide = switch (fit) {
            case SEMI_OVER -> 0.5;
            case OVER -> 1.0;
            default -> 0;
        };
        return switch (item) {
            case CHEST -> CHEST_STEP.get(subType) + wide;
            case SHOULDER -> 1.5 + wide;
            case THIGH -> 1.0 + wide;
            case WAIST -> "TRAINING_PANTS".equals(subType) ? 3.0 : 2.5;
            case TOTAL_LENGTH -> "COAT".equals(subType) ? 2.5 : 2.0;
            case HIP -> 2.0;
            case SLEEVE -> 1.0;
            case RISE, HEM -> 0.5;
        };
    }

    /** 브랜드 편차(-2~2)에 곱하는 값. 가슴은 ±0.5cm, 총장과 엉덩이는 ±2cm, 나머지는 ±1cm까지 흔들린다. */
    private static double biasWeight(MeasurementItem item) {
        return switch (item) {
            // 가슴은 추천의 핏 보정과 셔츠 보정이 기대는 값이라 브랜드 편차를 작게 둔다
            case CHEST -> 0.25;
            case TOTAL_LENGTH, HIP -> 1.0;
            default -> 0.5;
        };
    }

    /**
     * 핏에 따라 달라지는 실측(cm, 레귤러 기준). 사이즈 추천의 핏 보정(설계서 6.3)과 같은 값을 쓴다.
     * 가슴은 슬림→레귤러 2.5, 레귤러→세미오버 4.5, 세미오버→오버 5. 허벅지는 한 단계에 2, 엉덩이는 1.5.
     * 어깨너비와 밑단은 추천에 보정이 없어 한 단계에 2와 1.5로 둔다.
     */
    private static double fitOffset(Fit fit, MeasurementItem item) {
        int level = fit.ordinal() - Fit.REGULAR.ordinal();
        return switch (item) {
            case CHEST -> switch (fit) {
                case SLIM -> -2.5;
                case REGULAR -> 0;
                case SEMI_OVER -> 4.5;
                case OVER -> 9.5;
            };
            case SHOULDER, THIGH -> 2.0 * level;
            case HIP, HEM -> 1.5 * level;
            default -> 0;
        };
    }

    /** 드롭숄더는 어깨선이 팔 쪽으로 내려와 어깨너비가 6cm 넓고 그만큼 소매가 짧다(소매 -3cm). */
    private static double shoulderOffset(ShoulderType shoulderType, MeasurementItem item) {
        if (shoulderType != ShoulderType.DROP) {
            return 0;
        }
        return switch (item) {
            case SHOULDER -> 6.0;
            case SLEEVE -> -3.0;
            default -> 0;
        };
    }

    /**
     * 실루엣에 따라 달라지는 바지 실측(cm, 스트레이트 기준). 시연용으로 정한 값이다.
     * 벌룬은 허벅지 +3, 엉덩이 +3으로 넓고 밑단은 -1로 모인다. 테이퍼드는 밑단 -2.5, 조거는 밑단 -4,
     * 부츠컷은 밑단 +3이다. 브랜드 편차(허벅지·밑단 ±1)보다 커서 같은 조건이면 실루엣 차이가 항상 드러난다.
     */
    static double silhouetteOffset(Silhouette silhouette, MeasurementItem item) {
        if (silhouette == null) {
            return 0;
        }
        return switch (silhouette) {
            case STRAIGHT -> 0;
            case BALLOON -> switch (item) {
                case THIGH, HIP -> 3.0;
                case HEM -> -1.0;
                default -> 0;
            };
            case TAPERED -> item == MeasurementItem.HEM ? -2.5 : 0;
            case JOGGER -> item == MeasurementItem.HEM ? -4.0 : 0;
            case BOOTCUT -> item == MeasurementItem.HEM ? 3.0 : 0;
        };
    }

    /** 품절 10%, 저재고(1~5) 15%, 그 외 6~100. 번호가 25의 배수인 상품은 전 사이즈 품절. */
    private static int quantity(Random r, long id) {
        int roll = r.nextInt(100);
        int low = 1 + r.nextInt(5);
        int normal = 6 + r.nextInt(95);
        if (id % SOLD_OUT_EVERY == 0 || roll < 10) {
            return 0;
        }
        return roll < 25 ? low : normal;
    }
}
