package com.fitory.order.api;

import com.fitory.order.application.CancelCommand;
import com.fitory.order.domain.CancelReason;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CancelRequest(@NotEmpty List<@Valid CancelLineRequest> lines,
                            @NotNull CancelReason reasonCode,
                            @Size(max = 200) String reasonDetail) {

    CancelCommand toCommand() {
        return new CancelCommand(lines.stream().map(CancelLineRequest::toInput).toList(), reasonCode, reasonDetail);
    }
}
