package com.fitory.size.domain;

/** 기준 옷을 입어 본 느낌. 추천 가중치에만 쓴다(2-B 설계서 4.3). */
public enum FitFeedback {
    /** 큼 */
    LOOSE,
    /** 잘 맞음 */
    GOOD,
    /** 작음 */
    TIGHT
}
