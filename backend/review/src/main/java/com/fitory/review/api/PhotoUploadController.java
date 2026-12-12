package com.fitory.review.api;

import com.fitory.review.application.photo.PhotoUploadService;
import com.fitory.review.application.photo.PhotoUploadView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "후기 사진", description = "브라우저가 R2에 바로 올릴 주소를 받는다")
@SecurityRequirement(name = "cookieAuth")
@RestController
public class PhotoUploadController {

    private final PhotoUploadService service;

    public PhotoUploadController(PhotoUploadService service) {
        this.service = service;
    }

    @Operation(summary = "사진 업로드 주소 (PUT, 10분 유효. jpg·png·webp, 5MB까지. R2에 닿지 않으면 503)")
    @PostMapping("/api/reviews/photo-uploads")
    ResponseEntity<PhotoUploadView> start(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                          @Valid @RequestBody PhotoUploadRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.start(memberId, req.contentType(), req.size()));
    }
}
