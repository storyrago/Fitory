package com.fitory.order.application;

import com.fitory.order.domain.CancelReason;
import java.util.List;

public record CancelCommand(List<CancelLineInput> lines, CancelReason reasonCode, String reasonDetail) {
}
