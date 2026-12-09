package com.fitory.member.application;

import com.fitory.member.domain.Address;
import com.fitory.member.domain.AddressPolicy;
import com.fitory.member.domain.AddressRepository;
import com.fitory.member.domain.Member;
import com.fitory.member.domain.MemberRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 추가와 수정은 JPA 방식이다. 수정은 엔티티의 값만 바꾸면 트랜잭션이 끝날 때 UPDATE가 실행된다(변경 감지).
 * 삭제와 기본 지정 변경은 실행 순서가 중요하므로 저장소의 즉시 실행 쿼리(clearDefault, markDefault, deleteNow)를 쓴다.
 * 즉시 실행 쿼리를 부른 뒤에는 엔티티의 값을 바꾸지 않고 즉시 실행 쿼리로 이어 간다.
 */
@Service
public class AddressService {

    private final AddressRepository addresses;
    private final MemberRepository members;
    private final Clock clock;

    public AddressService(AddressRepository addresses, MemberRepository members, Clock clock) {
        this.addresses = addresses;
        this.members = members;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Address> list(long memberId) {
        return addresses.findAllOf(memberId);
    }

    /** order가 주문에 복사할 배송지. 탈퇴한 회원이면 없는 것으로 본다. 탈퇴 회원의 주문은 여기서 막힌다. */
    @Transactional(readOnly = true)
    public Address findForOrder(long memberId, long addressId) {
        if (members.findById(memberId).filter(Member::isActive).isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        return find(memberId, addressId);
    }

    @Transactional
    public Address add(long memberId, AddressInput in) {
        boolean isDefault = AddressPolicy.defaultForNew(addresses.countByMemberId(memberId));
        return addresses.save(new Address(memberId, in.label(), in.recipient(), in.phone(),
                in.zipcode(), in.address1(), in.address2(), isDefault, clock.instant()));
    }

    @Transactional
    public Address update(long memberId, long id, AddressInput in) {
        Address found = find(memberId, id);
        found.change(in.label(), in.recipient(), in.phone(), in.zipcode(), in.address1(), in.address2());
        return found;
    }

    @Transactional
    public void delete(long memberId, long id) {
        Address found = find(memberId, id);
        // 삭제가 먼저 실행되어야 한다. 승격이 먼저 실행되면 기본 배송지가 잠깐 두 개가 되어 DB가 거부한다
        addresses.deleteNow(id);
        AddressPolicy.successorAfterDelete(found, addresses.findAllOf(memberId))
                .ifPresent(successor -> addresses.markDefault(successor.getId()));
    }

    /** 기존 기본 지정 해제와 새 지정은 한 트랜잭션이다. */
    @Transactional
    public void makeDefault(long memberId, long id) {
        find(memberId, id);
        // 해제가 먼저 실행되어야 한다
        addresses.clearDefault(memberId);
        addresses.markDefault(id);
    }

    /** "이 번호이면서 이 회원의 것"으로 찾는다. 남의 배송지는 없는 것과 같다. */
    private Address find(long memberId, long id) {
        return addresses.findByIdAndMemberId(id, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }
}
