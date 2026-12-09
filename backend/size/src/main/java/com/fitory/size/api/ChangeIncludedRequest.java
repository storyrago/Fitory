package com.fitory.size.api;

import jakarta.validation.constraints.NotNull;

public record ChangeIncludedRequest(@NotNull Boolean included) {}
