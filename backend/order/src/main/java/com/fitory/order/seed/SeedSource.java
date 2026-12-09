package com.fitory.order.seed;

import java.util.List;
import java.util.OptionalLong;

/** 시연 회원과 상품을 찾는 경계. member와 product의 시드가 끝나기 전에는 빈 값을 돌려준다. */
public interface SeedSource {

    OptionalLong memberIdByEmail(String email);

    /** product의 시드가 끝나 상품을 찾을 수 있으면 true. product 시드는 한 트랜잭션이라 상품이 하나라도 보이면 끝난 것이다. */
    boolean productsReady();

    /**
     * 판매 중인 상품 중 세부 유형과 핏이 맞고 의도한 사이즈가 있는 것의 사이즈 옵션 번호.
     * labels는 의도한 사이즈의 표기다. 앞의 표기가 있는 상품을 먼저 고르고, 그런 상품이 없을 때만 뒤의 표기를 본다.
     * 그 핏에 맞는 상품이 없으면 같은 세부 유형의 다른 핏 상품을 쓴다.
     * silhouette가 있으면 핏이 맞는 상품 중 그 실루엣인 것을 먼저 고른다. 없으면 다른 실루엣을 쓴다. null이면 가리지 않는다.
     * 의도한 사이즈가 있는 상품이 없으면 빈 값이다. 다른 사이즈로 대체하지 않는다.
     */
    OptionalLong findVariant(String category, String subType, String fit, String silhouette, List<String> labels);
}
