package com.prime.generator.core.strategies;

import com.prime.generator.core.HelperClass;
import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

import java.util.Arrays;

public class SegmentSieve implements PrimeGenerator {

    public static final long SEG_SIZE = 1_000_000;
    private final HelperClass hc = new HelperClass();
    private final SimpleSieve simpleSieve = new SimpleSieve();

    @Override
    public long[] generatePrimes(long start, long end) {
        if(!hc.validate(start, end, getStrategy())){
            return new long[0];
        }

        // neglecting all negatives
        start = Math.max(start,2);

        //Primary check for small range up to 3 as end<4 would get sieve out
        if (end < 4) {
            int n = (int) (end - start + 1);
            long[] primes = new long[n];
            for (int k = 0; k < n; k++) {
                primes[k] = start + k;
            }
            return primes;
        }

        // Step-1
        long[] basePrimes = simpleSieve.generatePrimes(2L,  isqrt(end));
        // Buffer Array
        long[] buffer = new long[hc.estimateCap(start, end)];
        int cnt =0;

        boolean[] isComposite = new boolean[(int)SEG_SIZE];

        //Step-2 breaking is fixed segments of size 10^6
        for(long low = start; low<=end; low+=SEG_SIZE){
            long high = (end-low < SEG_SIZE)? end : low+SEG_SIZE-1L;
            int segLen = (int)(high-low+1);

            Arrays.fill(isComposite, 0, segLen, false);

            //Step-3 Mark multiples of each base prime within [low, high]
            for (long prime : basePrimes) {
                //finding first multiple
                long fmir = low + (prime - low % prime) % prime;
                long st = Math.max(fmir, prime * prime);

                for (long mul = st; mul <= high; mul += prime) {
                    isComposite[(int)(mul - low)] = true;

                    //Overflow protection
                    if (high - mul < prime)
                        break;
                }
            }

            //collecting primes in buffer
            for (long i = low; i <= high; i++) {
                if (!isComposite[(int) (i - low)]) {
                   if(cnt == buffer.length){
                       buffer= hc.growBuffer(buffer);
                   }
                   buffer[cnt++]=i;
                }
                if (i== high) break;
            }
            if (high == end) break;
        }
        return Arrays.copyOf(buffer, cnt);
    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.SEGMENT_SIEVE;
    }

    private long isqrt(long n) {
        long r = (long) Math.sqrt(n);

        while ((r + 1L)  <= n/(r + 1L) ) { //division avoids overflow
            r++;
        }

        while (r > n/r) {
            r--;
        }
        return r;
    }
}
