package com.prime.generator.core.strategies;

import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

import java.util.List;

public class SimpleSieve implements PrimeGenerator {
    @Override
    public List<Long> generatePrimes(long start, long end) {
        return List.of();
    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.SIMPLE_SIEVE;
    }
}
