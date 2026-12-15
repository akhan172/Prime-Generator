package com.prime.generator.core.strategies;

import com.prime.generator.core.HelperClass;
import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

import java.util.Arrays;

public class TrialDivisionStrategy implements PrimeGenerator {
    private final HelperClass hc = new HelperClass();

    @Override
    public long[] generatePrimes(long start, long end) {
        if(!hc.validate(start, end, getStrategy())){
            return new long[0];
        }

        long startIdx = Math.max(start, 2L);

        //Buffer initialize
        long[] buffer = new long[hc.estimateCap(startIdx,end)];
        int cnt = 0;

        if(startIdx<=2L){
            buffer[cnt++]=2L;
        }
        long i=Math.max(startIdx, 3L);
        if( i%2L == 0 ){
            i++;
        }
        for(; i<= end; i+=2L){
            if(isPrime(i)){
                if(cnt == buffer.length){
                    buffer=hc.growBuffer(buffer);
                }
                buffer[cnt++]=i;
            }
//            Overflow guard
            if( end-i < 2L) break;
        }
        return Arrays.copyOf(buffer, cnt);
    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.TRIAL_DIVISION;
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
