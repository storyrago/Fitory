package com.fitory.order.application;

public record AdminCancellationLine(long orderLineId, String productName, String sizeLabel, int unitPrice, int quantity) {
}
