package com.prime.generator.api.dto;

import com.prime.generator.engine.PrimeStrategy;
import jakarta.validation.constraints.NotNull;

public record PrimeRequest(
        @NotNull(message = "start is required")
        Long start,
        @NotNull(message = "end is required")
        Long end,
        PrimeStrategy strategy
) {
    //Default fallback strategy if strategy is null
    public PrimeStrategy effectiveStrategy() {
        return strategy != null ? strategy : PrimeStrategy.SEGMENT_SIEVE;
    }
}
