package com.fitory.ranking.application;

import java.util.List;

public record BestPageView(List<BestItemView> items, int page, int totalPages) {
}
