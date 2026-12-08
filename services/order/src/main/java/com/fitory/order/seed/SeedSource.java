package com.fitory.order.seed;

import java.util.List;
import java.util.OptionalLong;

/** 시연 회원과 상품을 찾는 경계. member와 product의 시드가 끝나기 전에는 빈 값을 돌려준다. */
public interface SeedSource {

    OptionalLong memberIdByEmail(String email);

    /**
     * 판매 중인 상품 중 세부 유형과 핏이 맞는 것의 사이즈 옵션 번호. 그 핏이 없으면 같은 세부 유형의 다른 핏 상품을 쓴다.
     * 사이즈는 labels 순서대로 찾고, 없으면 가운데 사이즈다.
     */
    OptionalLong findVariant(String category, String subType, String fit, List<String> labels);
}
