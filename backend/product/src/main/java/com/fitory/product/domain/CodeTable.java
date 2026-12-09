package com.fitory.product.domain;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 세부 유형과 카테고리의 짝, 세부 유형별 필수 실측 항목. 서비스가 시작할 때 DB에서 읽어 메모리에 둔다. */
public final class CodeTable {

    private final Map<String, SubType> subTypes = new LinkedHashMap<>();
    private final Map<String, List<MeasurementItem>> requiredItems;

    public CodeTable(List<SubType> subTypes, Map<String, List<MeasurementItem>> requiredItems) {
        subTypes.stream().sorted(Comparator.comparingInt(SubType::sortOrder))
                .forEach(s -> this.subTypes.put(s.code(), s));
        this.requiredItems = Map.copyOf(requiredItems);
    }

    public Optional<SubType> subType(String code) {
        return Optional.ofNullable(subTypes.get(code));
    }

    public List<SubType> subTypesOf(Category category) {
        return subTypes.values().stream().filter(s -> s.category() == category).toList();
    }

    /** 사이즈표의 열 순서대로 돌려준다. 모르는 세부 유형이면 빈 목록. */
    public List<MeasurementItem> requiredItems(String subTypeCode) {
        return requiredItems.getOrDefault(subTypeCode, List.of());
    }

    public boolean isPair(String subTypeCode, Category category) {
        return subType(subTypeCode).filter(s -> s.category() == category).isPresent();
    }
}
