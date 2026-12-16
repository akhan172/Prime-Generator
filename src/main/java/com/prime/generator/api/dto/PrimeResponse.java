package com.prime.generator.api.dto;

import com.prime.generator.engine.PrimeResult;
import com.prime.generator.engine.PrimeStrategy;

import java.time.Instant;

public record PrimeResponse(
        Instant timestamp,
        long start,
        long end,
        PrimeStrategy algorithm,
        int count,
        double elapsedMs,
        long[] primes
) {
    public static PrimeResponse from(PrimeResult result, Instant timestamp) {
        return new PrimeResponse(
                timestamp,
                result.start(),
                result.end(),
                result.strategy(),
                result.count(),
                result.elapsed().toNanos() / 1_000_000.0,
                result.primes()
        );
    }
}
