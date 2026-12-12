package com.fitory.review.domain;

/**
 * 작성자 이름을 가린다. 글자(코드 포인트) 수로 센다. 앞뒤 공백은 뺀다.
 * 한 글자 이하는 "*", 두 글자는 뒤를 가리고(김*), 세 글자 이상은 처음과 끝만 남긴다(김*수, 남**원).
 */
public final class NameMasker {

    private NameMasker() {}

    public static String mask(String name) {
        int[] cps = name == null ? new int[0] : name.strip().codePoints().toArray();
        if (cps.length <= 1) {
            return "*";
        }
        StringBuilder sb = new StringBuilder().appendCodePoint(cps[0]);
        if (cps.length == 2) {
            return sb.append('*').toString();
        }
        sb.append("*".repeat(cps.length - 2));
        return sb.appendCodePoint(cps[cps.length - 1]).toString();
    }
}
