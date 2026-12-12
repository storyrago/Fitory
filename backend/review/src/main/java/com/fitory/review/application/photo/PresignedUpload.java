package com.fitory.review.application.photo;

import java.time.Instant;

public record PresignedUpload(String url, Instant expiresAt) {
}
