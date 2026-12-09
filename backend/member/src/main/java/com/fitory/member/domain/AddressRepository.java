package com.fitory.member.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 기본 배송지는 회원당 하나라는 DB 인덱스가 있어서, 기본 지정을 바꾸는 동작은 실행 순서가 중요하다.
 * JPA는 엔티티의 변경을 모아 두었다가 UPDATE를 DELETE보다 먼저 실행하므로 순서를 보장하지 못한다.
 * 그래서 그 동작들은 @Modifying 쿼리로 둔다. @Modifying 쿼리는 부르는 즉시 실행된다.
 *
 * 즉시 실행한 쿼리는 JPA가 들고 있는 엔티티를 거치지 않고 DB를 직접 바꾼다.
 * 이미 읽어 둔 엔티티가 옛 값을 들고 있지 않도록 clearAutomatically로 실행 직후에 모두 비운다.
 */
public interface AddressRepository extends JpaRepository<Address, Long> {

    /** 기본 배송지가 먼저, 그다음 최근에 만든 순서. */
    @Query("""
            select a from Address a
            where a.memberId = :memberId
            order by a.defaultAddress desc, a.createdAt desc, a.id desc""")
    List<Address> findAllOf(@Param("memberId") long memberId);

    Optional<Address> findByIdAndMemberId(long id, long memberId);

    long countByMemberId(long memberId);

    void deleteByMemberId(long memberId);

    @Modifying(clearAutomatically = true)
    @Query("update Address a set a.defaultAddress = false where a.memberId = :memberId and a.defaultAddress = true")
    void clearDefault(@Param("memberId") long memberId);

    @Modifying(clearAutomatically = true)
    @Query("update Address a set a.defaultAddress = true where a.id = :id")
    void markDefault(@Param("id") long id);

    @Modifying(clearAutomatically = true)
    @Query("delete from Address a where a.id = :id")
    void deleteNow(@Param("id") long id);
}
