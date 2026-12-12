package com.fitory.review.application.photo;

import java.time.Duration;
import java.util.Optional;

/** 사진 저장소(R2). 연결 실패나 설정 누락은 PhotoStorageUnavailableException. */
public interface PhotoStorage {

    /** 브라우저가 이 키로 바로 PUT할 주소. 서명에 Content-Type과 Content-Length를 넣어 다른 형식·크기로 올리지 못하게 한다. */
    PresignedUpload presignUpload(String objectKey, String contentType, long size, Duration ttl);

    /** 올라간 파일의 크기와 형식. 없으면 빈 값. */
    Optional<StoredObject> head(String objectKey);

    /** 지운다. 이미 없어도 성공으로 본다. */
    void delete(String objectKey);

    /** 화면에 보여 줄 공개 주소. 네트워크를 쓰지 않는다. */
    String publicUrl(String objectKey);
}
