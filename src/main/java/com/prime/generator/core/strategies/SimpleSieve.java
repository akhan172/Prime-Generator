package com.prime.generator.core.strategies;

import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SimpleSieve implements PrimeGenerator {
    @Override
    public List<Long> generatePrimes(long start, long end) {
        start=Math.max(start, 2L);
        if(end<2) return List.of();

        // Bool array
        boolean[] isPrime = new boolean[Math.toIntExact(end)+1];
        Arrays.fill(isPrime, true);

        isPrime[0]=false;
        isPrime[1]=false;
        for(long i = 2; i *i<=end; i++){
            if(isPrime[Math.toIntExact(i)]){
                for(long j=i*i; j<=end; j+=i){
                    isPrime[Math.toIntExact(j)]=false;
                }
            }
        }
        List<Long> primes = new ArrayList<>();
        for(long i=start; i<= end; i++){
            if(isPrime[Math.toIntExact(i)]){
                primes.add(i);
            }
        }
        return primes;

    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.SIMPLE_SIEVE;
    }
}
