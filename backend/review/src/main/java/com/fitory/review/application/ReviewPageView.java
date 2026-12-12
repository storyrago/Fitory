package com.fitory.review.application;

import java.util.List;

/** page는 1부터. */
public record ReviewPageView(List<ReviewView> items, long totalCount, int totalPages, int page) {
}
