package com.fitory.product.application;

/** 취소 복구 요청이 차감 기록과 맞지 않는다. 다시 시도해도 같으므로 재시도하지 않는다. */
public class StockRestoreRejectedException extends RuntimeException {

    public StockRestoreRejectedException(String message) {
        super(message);
    }
}
