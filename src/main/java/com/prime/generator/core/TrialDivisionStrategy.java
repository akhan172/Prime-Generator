package com.prime.generator.core;

import java.util.List;

public class TrialDivisionStrategy implements PrimeGeneration{

    @Override
    public List<Integer> generatePrime(int start, int end) {

        return List.of();
    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.TRIAL_DIVISION;
    }
    private boolean isPrime(int number) {
        if (number <= 1) {
            return false;
        }
        for (int i = 2; i <= Math.sqrt(number); i++) {
            if (number % i == 0) {
                return false;
            }
        }
        return true;
    }
}
