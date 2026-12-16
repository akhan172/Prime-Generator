package com.prime.generator.api.dto;

import com.prime.generator.api.entity.PrimeExecution;
import com.prime.generator.engine.PrimeStrategy;

import java.time.Instant;

public record PrimeExecutionDto(
        Long id,
        Instant executedAt,
        long rangeStart,
        long rangeEnd,
        PrimeStrategy strategy,
        int primesCount,
        double elapsedMillis
) {
    public static PrimeExecutionDto from(PrimeExecution entity) {
        return new PrimeExecutionDto(
                entity.getId(),
                entity.getExecutedAt(),
                entity.getRangeStart(),
                entity.getRangeEnd(),
                entity.getStrategy(),
                entity.getPrimesCount(),
                entity.getElapsedNanos() / 1_000_000.0
        );
    }
}
