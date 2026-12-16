package com.prime.generator.engine;

public interface PrimeGenerator {
    long[] generatePrimes(long start, long end);
    PrimeStrategy getStrategy();
}
