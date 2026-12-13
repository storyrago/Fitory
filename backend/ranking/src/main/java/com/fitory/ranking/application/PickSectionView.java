package com.fitory.ranking.application;

import java.util.List;

/** reason은 VIEWED(자주 봄) 또는 POPULAR_CATEGORY(대체 구역). category는 대체 구역 제목에 쓴다. */
public record PickSectionView(String subType, String subTypeName, String category, String reason,
                              List<PickItemView> items) {
}
