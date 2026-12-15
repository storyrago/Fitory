package com.fitory.product.infra.security;

public record VerifiedToken(long memberId, String role) {
}
