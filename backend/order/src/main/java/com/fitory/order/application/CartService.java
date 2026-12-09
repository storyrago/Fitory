package com.fitory.order.application;

import com.fitory.order.domain.CartItem;
import com.fitory.order.domain.CartItemRepository;
import com.fitory.order.domain.CartPolicy;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** product를 부르는 동안 DB 트랜잭션을 열어 두지 않는다. 트랜잭션은 DB를 바꾸는 부분에만 둔다. */
@Service
public class CartService {

    private final CartItemRepository items;
    private final ProductCatalog catalog;
    private final TransactionTemplate tx;
    private final Clock clock;

    public CartService(CartItemRepository items, ProductCatalog catalog, TransactionTemplate tx, Clock clock) {
        this.items = items;
        this.catalog = catalog;
        this.tx = tx;
        this.clock = clock;
    }

    public List<CartLine> list(long memberId) {
        List<CartItem> mine = items.findByMemberIdOrderByCreatedAtDescIdDesc(memberId);
        Map<Long, VariantInfo> infos = catalog.findVariants(mine.stream().map(CartItem::getVariantId).toList());
        return mine.stream().map(item -> new CartLine(item, infos.get(item.getVariantId()))).toList();
    }

    /** 같은 옵션이 이미 있으면 수량을 더한다. 품절이어도 담을 수 있다(장바구니는 주문이 아니다). */
    public CartItem add(long memberId, long variantId, int quantity) {
        requireQuantity(quantity);
        VariantInfo info = catalog.findVariants(List.of(variantId)).get(variantId);
        if (info == null || !info.onSale()) {
            throw ApiException.withDetail(ErrorCode.PRODUCT_NOT_AVAILABLE, new UnavailableDetail(List.of(variantId)));
        }
        return tx.execute(status -> {
            Instant now = clock.instant();
            Optional<CartItem> existing = items.findByMemberIdAndVariantId(memberId, variantId);
            if (existing.isPresent()) {
                CartItem item = existing.get();
                if (!CartPolicy.validQuantity(item.getQuantity() + quantity)) {
                    throw new ApiException(ErrorCode.CART_LIMIT_EXCEEDED);
                }
                item.add(quantity, now);
                return item;
            }
            if (items.countByMemberId(memberId) >= CartPolicy.MAX_LINES) {
                throw new ApiException(ErrorCode.CART_LIMIT_EXCEEDED);
            }
            return items.save(new CartItem(memberId, variantId, quantity, now));
        });
    }

    @Transactional
    public CartItem changeQuantity(long memberId, long cartItemId, int quantity) {
        requireQuantity(quantity);
        CartItem item = find(memberId, cartItemId);
        item.changeQuantity(quantity, clock.instant());
        return item;
    }

    @Transactional
    public void remove(long memberId, long cartItemId) {
        items.delete(find(memberId, cartItemId));
    }

    /** "이 번호이면서 이 회원의 것"으로 찾는다. 남의 줄은 없는 것과 같다. */
    private CartItem find(long memberId, long cartItemId) {
        return items.findByIdAndMemberId(cartItemId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.CART_ITEM_NOT_FOUND));
    }

    private static void requireQuantity(int quantity) {
        if (!CartPolicy.validQuantity(quantity)) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "quantity", "수량은 1~10이어야 합니다.");
        }
    }
}
