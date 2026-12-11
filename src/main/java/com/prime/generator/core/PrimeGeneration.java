package com.prime.generator.core;

import java.util.List;

public interface PrimeGeneration {
    List<Integer> generatePrime(int start, int end);
    PrimeStrategy getStrategy();
}
