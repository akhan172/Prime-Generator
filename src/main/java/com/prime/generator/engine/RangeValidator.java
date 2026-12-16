package com.prime.generator.engine;

import com.prime.generator.engine.exceptions.InvalidRangeException;

import java.util.Arrays;
import java.util.Objects;

public final class RangeValidator {

    private RangeValidator() { }   // utility class, not instantiable

    public static final long TD_MAX_VALUE = 10_000_000L;              // 10^7
    public static final long TD_MAX_RANGE = 1_000_000L;               // 10^6

    public static final long SIMPLE_SIEVE_MAX_VALUE = 100_000_000L;   // 10^8
    public static final long SIMPLE_SIEVE_MAX_RANGE = 100_000_000L;   // 10^8

    public static final long BITSET_SIEVE_MAX_VALUE = 500_000_000L;   // 5x10^8
    public static final long BITSET_SIEVE_MAX_RANGE = 500_000_000L;       // 5 * 10^8

    public static final long SEG_SIEVE_MAX_VALUE = 100_000_000_000_000L; // 10^14
    public static final long SEG_SIEVE_MAX_RANGE = 10_000_000L;             // 10^7

    public static boolean validate(long start, long end, PrimeStrategy strategy) {
        Objects.requireNonNull(strategy, "Strategy must not be null");

        if (start > end) {
            throw new InvalidRangeException("Start must be less than or equal to end");
        }

        if (end < 2) {
            return false;  // nothing to generate — no strategy-specific limits apply
        }

        switch (strategy) {
            case TRIAL_DIVISION -> validateRange(start, end,
                    TD_MAX_VALUE, TD_MAX_RANGE,
                    "Trial division", "10^7", "10^6");

            case SIMPLE_SIEVE -> validateRange(start, end,
                    SIMPLE_SIEVE_MAX_VALUE, SIMPLE_SIEVE_MAX_RANGE,
                    "Simple sieve", "10^8", "10^8");

            case BITSET_SIEVE -> validateRange(start, end,
                    BITSET_SIEVE_MAX_VALUE, BITSET_SIEVE_MAX_RANGE,
                    "BitSet sieve", "5 * 10^8", "5 * 10^8");
            case SEGMENT_SIEVE -> validateRange(start, end,
                    SEG_SIEVE_MAX_VALUE, SEG_SIEVE_MAX_RANGE,
                    "Segmented sieve", "10^14", "10^7");

            default -> throw new InvalidRangeException(
                    "Unsupported strategy: " + strategy);
        }
        return true;
    }

    private static void validateRange(long start, long end,
                                      long maxValue, long maxRange,
                                      String name, String maxValueLabel, String maxRangeLabel) {
        if (end > maxValue) {
            throw new InvalidRangeException(
                    name + ": end exceeds maximum allowed value of " + maxValueLabel);
        }
        start = Math.max(start, 2L);
        if (end - start + 1 > maxRange) {
            throw new InvalidRangeException(
                    name + ": range exceeds maximum allowed span of " + maxRangeLabel);
        }
    }
}