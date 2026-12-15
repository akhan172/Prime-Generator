package com.prime.generator.core.strategies;

import com.prime.generator.core.HelperClass;
import com.prime.generator.core.PrimeGenerator;
import com.prime.generator.core.PrimeStrategy;

public class SimpleSieve implements PrimeGenerator {

    HelperClass hc = new HelperClass();

    @Override
    public long[] generatePrimes(long start, long end) {
        // Validation
        if(!hc.validate(start, end, getStrategy())){
            return new long[0];
        }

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

        int cnt=0;
        for(int i=(int)start; i<= end; i++){
            if(!isComposite[i]){
                cnt++;
            }
        }
        long[] primes = new long[cnt];
        cnt=0;
        for(int i=(int)start; i<= end; i++){
            if(!isComposite[i]){
                primes[cnt++]=i;
            }
        }
        return primes;

    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.SIMPLE_SIEVE;
    }
}
