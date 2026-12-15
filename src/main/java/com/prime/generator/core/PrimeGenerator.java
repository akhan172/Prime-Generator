package com.prime.generator.core;

import java.util.List;

public interface PrimeGenerator {
    long[] generatePrimes(long start, long end);
    PrimeStrategy getStrategy();
}
