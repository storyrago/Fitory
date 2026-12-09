package com.fitory.order.saga;

/**
 * 단계별 시간 초과와 되돌리기 재시도 최대 간격. 설정값을 워크플로 입력으로 넘긴다.
 * 워크플로 코드가 설정을 직접 읽으면 재실행할 때 값이 바뀔 수 있다. 입력은 기록에 남으므로 항상 같다.
 */
public record SagaTimeouts(long stockMillis, long paymentMillis, long maxRetryIntervalMillis) {
}
