package com.fitory.ranking.infra.security;

public record VerifiedToken(long memberId, String role) {
}
