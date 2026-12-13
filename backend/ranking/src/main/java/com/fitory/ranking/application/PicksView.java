package com.fitory.ranking.application;

import java.util.List;

public record PicksView(boolean personalized, List<PickSectionView> sections) {
}
