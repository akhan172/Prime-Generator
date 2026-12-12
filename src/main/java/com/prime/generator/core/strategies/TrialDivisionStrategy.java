package com.prime.generator.core.strategies;

import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

import java.util.ArrayList;
import java.util.List;

public class TrialDivisionStrategy implements PrimeGenerator {

    @Override
    public List<Long> generatePrimes(long start, long end) {
        if (end < 2) {
            return List.of();
        }
        List<Long> primes = new ArrayList<>();
        for(long i=Math.max(start, 2L); i<= end; i++){
            if(isPrime(i)){
                primes.add(i);
            }
        }
        return primes;
    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.TRIAL_DIVISION;
    }
    private boolean isPrime(long num) {
        if(num<2L) return false;
        if(num == 2L) return true;
        if(num%2L == 0) return false;
        for (long i = 3L; i <= num/i ; i+=2) {
            if (num % i == 0) {
                return false;
            }
        }
        return true;
    }
}
