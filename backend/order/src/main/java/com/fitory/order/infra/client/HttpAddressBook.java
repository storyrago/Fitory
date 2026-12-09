package com.fitory.order.infra.client;

import com.fitory.order.application.AddressBook;
import com.fitory.order.application.ApiException;
import com.fitory.order.application.ErrorCode;
import com.fitory.order.domain.ShippingAddress;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpAddressBook implements AddressBook {

    private static final Logger log = LoggerFactory.getLogger(HttpAddressBook.class);

    /** member 응답 중 주문에 복사할 필드. */
    record AddressJson(String recipient, String phone, String zipcode, String address1, String address2) {}

    private final RestClient memberClient;

    public HttpAddressBook(@Qualifier("memberClient") RestClient memberClient) {
        this.memberClient = memberClient;
    }

    @Override
    public Optional<ShippingAddress> find(long memberId, long addressId) {
        try {
            AddressJson a = memberClient.get()
                    .uri("/internal/members/{memberId}/addresses/{addressId}", memberId, addressId)
                    .retrieve()
                    .body(AddressJson.class);
            return Optional.ofNullable(a)
                    .map(x -> new ShippingAddress(x.recipient(), x.phone(), x.zipcode(), x.address1(), x.address2()));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            log.warn("member에 배송지를 묻지 못했습니다: {}", e.getMessage());
            throw new ApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
        }
    }
}
