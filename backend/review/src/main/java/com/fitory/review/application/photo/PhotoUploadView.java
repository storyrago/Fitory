package com.fitory.review.application.photo;

import java.time.Instant;

public record PhotoUploadView(String objectKey, String uploadUrl, Instant expiresAt) {
}
