package com.fitory.review.infra;

import com.fitory.review.application.ReviewProperties;
import com.fitory.review.application.photo.PhotoStorage;
import com.fitory.review.application.photo.PhotoStorageUnavailableException;
import com.fitory.review.domain.ReviewPhoto;
import com.fitory.review.domain.ReviewPhotoRepository;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 후기에 붙지 않은 사진(올리고 저장하지 않음, 고치며 뺌, 후기 삭제)을 올린 지 하루가 지나면 R2와 DB에서 지운다(설계서 6.4).
 * R2 삭제가 실패한 행은 남겨 두고 다음 주기에 다시 한다. 그래서 행이 있으면 R2 파일도 있을 수 있다는 것만 보장한다.
 */
@Component
public class OrphanPhotoCleaner {

    private static final Logger log = LoggerFactory.getLogger(OrphanPhotoCleaner.class);

    private final ReviewPhotoRepository photos;
    private final PhotoStorage storage;
    private final TransactionTemplate tx;
    private final ReviewProperties props;
    private final Clock clock;

    public OrphanPhotoCleaner(ReviewPhotoRepository photos, PhotoStorage storage, TransactionTemplate tx,
                              ReviewProperties props, Clock clock) {
        this.photos = photos;
        this.storage = storage;
        this.tx = tx;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${review.photo.cleanup-delay}", initialDelayString = "${review.photo.cleanup-delay}")
    void run() {
        int deleted = cleanOnce();
        if (deleted > 0) {
            log.info("후기에 붙지 않은 사진 {}장을 지웠습니다", deleted);
        }
    }

    /** 지운 행 수. 한 번에 cleanup-batch-size장까지. */
    public int cleanOnce() {
        List<ReviewPhoto> orphans = tx.execute(status -> photos.findOrphans(
                clock.instant().minus(props.photo().orphanTtl()), Limit.of(props.photo().cleanupBatchSize())));
        int deleted = 0;
        for (ReviewPhoto photo : orphans == null ? List.<ReviewPhoto>of() : orphans) {
            try {
                storage.delete(photo.getObjectKey());
            } catch (PhotoStorageUnavailableException e) {
                log.warn("남은 사진 {}을 R2에서 지우지 못했습니다. 다음에 다시 합니다: {}", photo.getObjectKey(), e.getMessage());
                continue;
            }
            Integer rows = tx.execute(status -> photos.deleteOrphan(photo.getId()));
            deleted += rows == null ? 0 : rows;
        }
        return deleted;
    }
}
