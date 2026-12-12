package com.fitory.review.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewPhotoRepository extends JpaRepository<ReviewPhoto, Long> {

    /** 붙이기 전에 잠근다. 같은 키를 두 후기에 동시에 붙이려 하면 뒤의 것은 "이미 붙음"을 본다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ReviewPhoto p where p.objectKey = :objectKey")
    Optional<ReviewPhoto> findByObjectKeyForUpdate(@Param("objectKey") String objectKey);

    @Query("select p from ReviewPhoto p where p.reviewId in :reviewIds order by p.reviewId, p.position")
    List<ReviewPhoto> findAttached(@Param("reviewIds") Collection<Long> reviewIds);

    /**
     * 이 후기의 사진을 모두 뗀다. 수정할 때 새 목록으로 다시 붙이기 전에 부른다.
     * 먼저 바뀐 엔티티를 DB에 쓰고(flush), 끝나면 영속성 컨텍스트를 비운다(clear). 이후에 읽는 사진은 DB의 새 값이다.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ReviewPhoto p set p.reviewId = null, p.position = null where p.reviewId = :reviewId")
    int detachAll(@Param("reviewId") long reviewId);

    /** 후기에 붙지 않았고 before보다 먼저 만든 사진. 오래된 것부터. */
    @Query("""
            select p from ReviewPhoto p where p.reviewId is null and p.createdAt < :before
            order by p.createdAt, p.id""")
    List<ReviewPhoto> findOrphans(@Param("before") Instant before, Limit limit);

    /** 그 사이에 다시 붙지 않았을 때만 지운다. */
    @Modifying
    @Query("delete from ReviewPhoto p where p.id = :id and p.reviewId is null")
    int deleteOrphan(@Param("id") long id);
}
