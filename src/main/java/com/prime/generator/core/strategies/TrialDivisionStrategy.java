package com.prime.generator.core.strategies;

import com.prime.generator.core.InvalidRangeException;
import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

import java.util.ArrayList;
import java.util.List;

public class TrialDivisionStrategy implements PrimeGenerator {
    public static final long MAX_END = 10_000_000L;
    public static final long MAX_RANGE = 1_000_000;
    @Override
    public List<Long> generatePrimes(long start, long end) {
        if (end < 2) {
            return List.of();
        }
        validate(start, end);
        List<Long> primes = new ArrayList<>();

        if(start<=2L){
            start=2L;
            primes.add(2L);
        }
        long i=Math.max(start, 3L);
        if( i%2L == 0 ){
            i++;
        }
        for(; i<= end; i+=2L){
            if(isPrime(i)){
                primes.add(i);
            }
//            Overflow guard
//            if( end-i < 2L) break;
        }
        return primes;
    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.TRIAL_DIVISION;
    }

    private void validate(long start, long end){
        if(start>end){
            throw new InvalidRangeException("Start can not be greater than end");
        }
        if(end>MAX_END){
            throw new InvalidRangeException("It exceed the maximum value allowed i.e "+MAX_END);
        }
        if(end-start+1 > MAX_RANGE){
            throw new InvalidRangeException("It exceeds the maximum allowed range of "+MAX_RANGE);
        }
    }

    private boolean isPrime(long num) {
        if(num<2L) return false;

        if(num == 2L || num == 3L) return true;

        if(num%2L == 0 || num%3L == 0) return false;

        for (long i = 5L; i <= num/i ; i+=6) {
            if (num % i == 0 || num % (i+2) == 0) {
                return false;
            }
        }
        return true;
    }
}
