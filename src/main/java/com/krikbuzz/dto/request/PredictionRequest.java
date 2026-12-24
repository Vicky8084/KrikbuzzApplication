package com.krikbuzz.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PredictionRequest(
        @NotNull @Min(1) @Max(2) Integer innings,
        @NotNull @Min(1) @Max(20) Integer over,
        @NotNull String bucket) {}
