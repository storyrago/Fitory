package com.fitory.order.application;

public record CancelLineInput(long orderLineId, int quantity) {
}
