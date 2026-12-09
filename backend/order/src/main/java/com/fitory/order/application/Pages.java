package com.fitory.order.application;

/** 화면이 보낸 페이지 번호를 읽는다. 없으면 1. */
final class Pages {

    private Pages() {}

    static int parse(String page) {
        if (page == null) {
            return 1;
        }
        try {
            int p = Integer.parseInt(page);
            if (p >= 1) {
                return p;
            }
        } catch (NumberFormatException ignored) {
            // 아래에서 같은 오류로 응답한다
        }
        throw ApiException.field(ErrorCode.INVALID_INPUT, "page", "페이지는 1 이상의 숫자여야 합니다.");
    }
}
