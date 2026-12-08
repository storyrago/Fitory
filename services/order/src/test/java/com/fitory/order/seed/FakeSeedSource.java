package com.fitory.order.seed;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

/** member와 product 대신 테스트가 넣은 회원과 옵션 번호를 돌려준다. */
class FakeSeedSource implements SeedSource {

    private final Map<String, Long> members = new HashMap<>();
    private final Map<String, Long> variants = new HashMap<>();
    final List<String> requestedCategories = new ArrayList<>();

    void member(String email, long id) {
        members.put(email, id);
    }

    void variant(String subType, String fit, long variantId) {
        variants.put(subType + "/" + fit, variantId);
    }

    void removeVariant(String subType, String fit) {
        variants.remove(subType + "/" + fit);
    }

    @Override
    public OptionalLong memberIdByEmail(String email) {
        Long id = members.get(email);
        return id == null ? OptionalLong.empty() : OptionalLong.of(id);
    }

    @Override
    public OptionalLong findVariant(String category, String subType, String fit, List<String> labels) {
        requestedCategories.add(category);
        Long id = variants.get(subType + "/" + fit);
        return id == null ? OptionalLong.empty() : OptionalLong.of(id);
    }
}
