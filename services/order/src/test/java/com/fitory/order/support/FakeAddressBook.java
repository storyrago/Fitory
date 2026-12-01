package com.fitory.order.support;

import com.fitory.order.application.AddressBook;
import com.fitory.order.application.ApiException;
import com.fitory.order.application.ErrorCode;
import com.fitory.order.domain.ShippingAddress;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** member 대신 테스트가 넣은 배송지를 돌려준다. 남의 배송지나 없는 배송지는 빈 값이다. */
public class FakeAddressBook implements AddressBook {

    private record Key(long memberId, long addressId) {}

    private final Map<Key, ShippingAddress> addresses = new ConcurrentHashMap<>();
    private volatile boolean down;

    public void put(long memberId, long addressId, ShippingAddress address) {
        addresses.put(new Key(memberId, addressId), address);
    }

    public void down(boolean down) {
        this.down = down;
    }

    public void reset() {
        addresses.clear();
        down = false;
    }

    @Override
    public Optional<ShippingAddress> find(long memberId, long addressId) {
        if (down) {
            throw new ApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
        }
        return Optional.ofNullable(addresses.get(new Key(memberId, addressId)));
    }
}
