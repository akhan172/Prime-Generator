package com.prime.generator.core;

import java.util.List;

public interface PrimeGenerator {
    List<Long> generatePrimes(long start, long end);
    PrimeStrategy getStrategy();
}
