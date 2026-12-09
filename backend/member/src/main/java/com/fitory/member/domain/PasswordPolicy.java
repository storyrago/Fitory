package com.fitory.member.domain;

/** 8자 이상 64자 이하, 영문과 숫자와 특수문자를 각각 하나 이상 포함. */
public final class PasswordPolicy {

    private PasswordPolicy() {}

    public static boolean isValid(String raw) {
        if (raw == null || raw.length() < 8 || raw.length() > 64) {
            return false;
        }
        boolean letter = false;
        boolean digit = false;
        boolean special = false;
        for (char c : raw.toCharArray()) {
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                letter = true;
            } else if (c >= '0' && c <= '9') {
                digit = true;
            } else if (!Character.isWhitespace(c)) {
                special = true;
            }
        }
        return letter && digit && special;
    }
}
