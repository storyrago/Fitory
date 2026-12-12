package com.fitory.review.infra.security;

public record VerifiedToken(long memberId, String role) {
}
