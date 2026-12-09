package com.fitory.size.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 회원의 평소 사이즈. 상의와 바지는 각각 비어 있을 수 있다. 라벨이 표에 있는지는 SizeProfileService가 확인한다. */
@Entity
@Table(name = "member_size_profiles")
public class MemberSizeProfile {

    @Id
    private Long memberId;

    @Enumerated(EnumType.STRING)
    private SizeSystem topSystem;
    private String topLabel;

    @Enumerated(EnumType.STRING)
    private SizeSystem bottomSystem;
    private String bottomLabel;

    @Enumerated(EnumType.STRING)
    private Fit usualFit;

    private Instant updatedAt;

    protected MemberSizeProfile() {}

    public MemberSizeProfile(long memberId) {
        this.memberId = memberId;
    }

    /** 통째로 바꾼다. null이면 그 항목을 비운다. */
    public void change(SizeSystem topSystem, String topLabel, SizeSystem bottomSystem, String bottomLabel,
                       Fit usualFit, Instant now) {
        this.topSystem = topSystem;
        this.topLabel = topLabel;
        this.bottomSystem = bottomSystem;
        this.bottomLabel = bottomLabel;
        this.usualFit = usualFit;
        this.updatedAt = now;
    }

    /** 주로 입는 핏. 고르지 않았으면 REGULAR로 본다. */
    public Fit effectiveUsualFit() {
        return usualFit == null ? Fit.REGULAR : usualFit;
    }

    public Long getMemberId() { return memberId; }
    public SizeSystem getTopSystem() { return topSystem; }
    public String getTopLabel() { return topLabel; }
    public SizeSystem getBottomSystem() { return bottomSystem; }
    public String getBottomLabel() { return bottomLabel; }
    public Fit getUsualFit() { return usualFit; }
    public Instant getUpdatedAt() { return updatedAt; }
}
