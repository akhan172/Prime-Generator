package com.prime.generator.engine;

import com.prime.generator.engine.exceptions.InvalidRangeException;

import java.time.Duration;
import java.util.Objects;

public record PrimeResult (
        long start,
        long end,
        PrimeStrategy strategy,
        long[] primes,
        Duration elapsed
){
    public PrimeResult{
        // Null Validation
        Objects.requireNonNull(strategy, "strategy cannot be null");
        Objects.requireNonNull(primes, "primes cannot be null");
        Objects.requireNonNull(elapsed, "elapsed cannot be null");

        // Range Validation
        if(start>end){
            throw new InvalidRangeException("Start cannot be greater than end");
        }
        // Duration validation
        if (elapsed.isNegative()) {
            throw new IllegalArgumentException("Elapsed duration cannot be negative");
        }

        // Defensive Copying
        //primes = List.copyOf(primes);
    }
    public int count(){
        return primes.length;
    }
}