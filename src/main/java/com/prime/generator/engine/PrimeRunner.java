package com.prime.generator.engine;

import java.time.Duration;
import java.util.Objects;


public final class PrimeRunner {

    private final PrimeGeneratorRegistry registry;

    public PrimeRunner(PrimeGeneratorRegistry registry){
        Objects.requireNonNull(registry, "Registry must not be null");
        this.registry = registry;
    }

    public PrimeResult run(PrimeStrategy strategy, long start, long end){

        Objects.requireNonNull(strategy, "Strategy must not be null");

        PrimeGenerator generator = registry.get(strategy);

        long t0 = System.nanoTime();
        long[] primes = generator.generatePrimes(start, end);
        long t1 = System.nanoTime() - t0;

        return new PrimeResult(start, end, strategy, primes, Duration.ofNanos(t1));
    }
}
