package com.prime.generator.core;

import java.util.Arrays;
import java.util.Objects;

public class HelperClass {

    public static final long TD_MAX_VALUE = 10_000_000L;              // 10^7
    public static final long TD_MAX_RANGE = 1_000_000L;               // 10^6

    public static final long SIMPLE_SIEVE_MAX_VALUE = 100_000_000L;   // 10^8
    public static final long SIMPLE_SIEVE_MAX_RANGE = 100_000_000L;   // 10^8

    public static final long SEG_SIEVE_MAX_VALUE = 10_000_000_000_000_000L; // 10^16
    public static final long SEG_SIEVE_MAX_RANGE = 10_000_000L;             // 10^7

    public boolean validate(long start, long end, PrimeStrategy strategy) {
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

            case SEGMENT_SIEVE -> validateRange(start, end,
                    SEG_SIEVE_MAX_VALUE, SEG_SIEVE_MAX_RANGE,
                    "Segmented sieve", "10^16", "10^7");

            default -> throw new InvalidRangeException(
                    "Unsupported strategy: " + strategy);
        }
        return true;
    }

    private void validateRange(long start, long end,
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

    public int estimateCap(long start, long end){
        long span = end-start+1;
        if(end<16L){
            return (int)span;
        }
        double estimate = (span/Math.log(end))*1.2+16;
        return (int) Math.min(span, Math.max(16L, (long)estimate));
    }

    public long[] growBuffer(long[] buffer){
        long doubled = (long) buffer.length * 2;
        int newLen = (int) Math.min(doubled, Integer.MAX_VALUE - 8);
        if (newLen <= buffer.length) {
            throw new IllegalStateException("Prime count exceeds maximum array size");
        }
        buffer = Arrays.copyOf(buffer, newLen);
        return buffer;
    }
}