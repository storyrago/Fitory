package com.fitory.size.api;

import com.fitory.size.domain.FitPreference;
import jakarta.validation.constraints.NotNull;

public record PreferenceRequest(@NotNull FitPreference preference) {}
