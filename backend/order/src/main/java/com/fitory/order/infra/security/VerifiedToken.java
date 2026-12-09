package com.fitory.order.infra.security;

public record VerifiedToken(long memberId, String role) {
}
