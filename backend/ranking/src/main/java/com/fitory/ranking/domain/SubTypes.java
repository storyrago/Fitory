package com.fitory.ranking.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 세부 유형 코드 표. product의 V2 마이그레이션(sub_types)과 같은 값이다.
 * 카테고리 코드는 바꾸지 않기로 했으므로(1-A) 받아 오지 않고 여기 둔다.
 */
public final class SubTypes {

    public record SubType(String code, Category category, String name, int sortOrder) {
    }

    private static final List<SubType> ALL = List.of(
            new SubType("SHORT_SLEEVE_TEE", Category.TOP, "반팔티", 1),
            new SubType("LONG_SLEEVE_TEE", Category.TOP, "긴팔티", 2),
            new SubType("SHIRT", Category.TOP, "셔츠", 3),
            new SubType("SWEATSHIRT", Category.TOP, "맨투맨", 4),
            new SubType("HOODIE", Category.TOP, "후드", 5),
            new SubType("KNIT", Category.TOP, "니트", 6),
            new SubType("JACKET", Category.OUTER, "자켓", 7),
            new SubType("COAT", Category.OUTER, "코트", 8),
            new SubType("PADDING", Category.OUTER, "패딩", 9),
            new SubType("JUMPER", Category.OUTER, "점퍼", 10),
            new SubType("CARDIGAN", Category.OUTER, "가디건", 11),
            new SubType("VEST", Category.OUTER, "베스트", 12),
            new SubType("DENIM", Category.BOTTOM, "데님", 13),
            new SubType("SLACKS", Category.BOTTOM, "슬랙스", 14),
            new SubType("COTTON_PANTS", Category.BOTTOM, "면바지", 15),
            new SubType("TRAINING_PANTS", Category.BOTTOM, "트레이닝", 16),
            new SubType("SHORTS", Category.BOTTOM, "반바지", 17));

    private static final Map<String, SubType> BY_CODE =
            ALL.stream().collect(Collectors.toMap(SubType::code, Function.identity()));

    private SubTypes() {}

    public static List<SubType> all() {
        return ALL;
    }

    public static Optional<SubType> of(String code) {
        return Optional.ofNullable(code == null ? null : BY_CODE.get(code));
    }

    /** 표의 순서. 모르는 코드는 맨 뒤. */
    public static int sortOrder(String code) {
        return of(code).map(SubType::sortOrder).orElse(Integer.MAX_VALUE);
    }
}
