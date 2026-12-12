package com.fitory.review.application.photo;

import com.fitory.review.application.ApiException;
import com.fitory.review.application.ErrorCode;
import com.fitory.review.application.ReviewProperties;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** 사진 형식·크기·개수 규칙과 파일 키 만들기. 값은 review.photo.* 설정을 따른다. */
@Component
public class PhotoRules {

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private final ReviewProperties.Photo photo;

    public PhotoRules(ReviewProperties props) {
        this.photo = props.photo();
    }

    /** 업로드 주소를 주기 전에 본다. */
    public void checkUpload(String contentType, long size) {
        if (!allowedType(contentType)) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "contentType", "jpg, png, webp 사진만 올릴 수 있어요.");
        }
        if (!allowedSize(size)) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "size",
                    "사진은 한 장에 %dMB까지 올릴 수 있어요.".formatted(photo.maxBytes().toMegabytes()));
        }
    }

    public String newObjectKey(long memberId, String contentType) {
        return "reviews/%d/%s.%s".formatted(memberId, UUID.randomUUID(), EXTENSIONS.get(contentType));
    }

    /** 후기 저장 때 받은 파일 키 목록. null이면 빈 목록. 개수가 넘거나 비었거나 겹치면 400. */
    public List<String> checkKeys(List<String> keys) {
        if (keys == null) {
            return List.of();
        }
        if (keys.size() > photo.maxCount()) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "photoKeys",
                    "사진은 %d장까지 올릴 수 있어요.".formatted(photo.maxCount()));
        }
        Set<String> seen = new HashSet<>();
        for (String key : keys) {
            if (key == null || key.isBlank() || !seen.add(key)) {
                throw ApiException.field(ErrorCode.INVALID_INPUT, "photoKeys", "사진 목록을 확인해 주세요.");
            }
        }
        return List.copyOf(keys);
    }

    /** R2에 실제로 올라간 파일이 규칙 안인지. 서명으로 막지만 한 번 더 본다. */
    public boolean acceptable(StoredObject stored) {
        return allowedType(stored.contentType()) && allowedSize(stored.size());
    }

    private boolean allowedType(String contentType) {
        return contentType != null && EXTENSIONS.containsKey(contentType) && photo.allowedTypes().contains(contentType);
    }

    private boolean allowedSize(long size) {
        return size > 0 && size <= photo.maxBytes().toBytes();
    }
}
