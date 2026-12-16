package com.prime.generator.api.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "prime.bulkhead") //for Yml configs
public record PrimeResilienceProperties(
        @Valid @NotNull LaneProperties fastLane,
        @Valid @NotNull LaneProperties heavyLane,
        @NotNull @Min(1) Long lightweightMaxRange,
        @NotNull @Min(1) Long lightweightMaxEnd,
        @NotNull @Min(1) Integer retryAfterSeconds
) {
    public record LaneProperties(
            @Min(1) Integer maxConcurrent,
            @NotNull Duration acquireTimeout
    ) { }
}
