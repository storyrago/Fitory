package com.fitory.review.domain;

/**
 * 후기를 저장할 때 size로 핏 이벤트를 보낼지 정한다. 핏이 새로 들어가거나 다른 값으로 바뀔 때만 보낸다.
 * 핏을 비우거나 후기를 지워도 마이페이지 핏 표시는 그대로 두므로 보내지 않는다(설계서 1.2).
 */
public final class FitMarkPolicy {

    private FitMarkPolicy() {}

    public static boolean shouldPublish(Fit before, Fit after) {
        return after != null && after != before;
    }
}
