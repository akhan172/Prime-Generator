package com.prime.generator.core.strategies;

import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SegmentSieve implements PrimeGenerator {
    @Override
    public List<Long> generatePrimes(long start, long end) {
        // neglecting all negatives
        start = Math.max(start,2);

        // Edge case handling
        if(end<start) return List.of();

        // Step-1
        List<Long> basePrime = new SimpleSieve().generatePrimes(0L, (long) Math.floor(Math.sqrt(end)));

        //Boolean array set Step-2
        boolean[] isPrime = new boolean[Math.toIntExact(end - start + 1)];
        Arrays.fill(isPrime, true);

        //Step-3
        for(long prime : basePrime){
            //finding first multiple
            long fmir = start + (prime - start % prime) % prime;
            //selecting the starting point
            long st = Math.max(fmir, prime*prime);
            for(long mul = st; mul <= end; mul+=prime){

                isPrime[Math.toIntExact( mul - start)]=false;

                //Overflow protection
                if(end - mul < prime) break;
            }
        }
        List<Long> primes = new ArrayList<>();
        for(long i=start; i<=end; i++){
            if(isPrime[Math.toIntExact(i-start)]){
                primes.add(i);
                //Overflow check
                if(i == end) break;
            }
        }
        return primes;
    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.SEGMENT_SIEVE;
    }
}
