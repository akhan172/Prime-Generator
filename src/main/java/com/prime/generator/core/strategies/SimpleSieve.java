package com.prime.generator.core.strategies;

import com.prime.generator.core.InvalidRangeException;
import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SimpleSieve implements PrimeGenerator {
    public static final long MAX_END = 100_000_000L;
    @Override
    public List<Long> generatePrimes(long start, long end) {
        // Validation
        validate(start, end);
        if(end<2) return List.of();

        start=Math.max(start, 2L);
        int limit = (int)end;

        // Bool array
        // false = prime, true = composite (avoids an extra Arrays.fill pass)
        boolean[] isComposite = new boolean[limit+1];

        isComposite[0]=true;
        isComposite[1]=true;
        //Marking all the even
        for(int i=4; i<=limit; i+=2){
            isComposite[i]=true;
        }

        for(int i = 3; i <=limit/i ; i+=2){
            if(!isComposite[i]){
                int step = 2*i;
                for(int j=i*i; j<=limit; j+=step){
                    isComposite[j]=true;
                }
            }
        }
        List<Long> primes = new ArrayList<>();
        for(int i=(int)start; i<= end; i++){
            if(!isComposite[i]){
                primes.add((long)i);
            }
        }
        return primes;

    }
    private void validate(long start, long end){
        if(start>end){
            throw new InvalidRangeException("Start can not be greater than end");
        }
        if(end>MAX_END){
            throw new InvalidRangeException("It exceeds the maximum allowed value i.e "+MAX_END);
        }
    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.SIMPLE_SIEVE;
    }
}
