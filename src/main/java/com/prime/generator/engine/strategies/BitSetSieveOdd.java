package com.prime.generator.engine.strategies;

import com.prime.generator.engine.PrimeGenerator;
import com.prime.generator.engine.PrimeStrategy;
import com.prime.generator.engine.RangeValidator;

public class BitSetSieveOdd implements PrimeGenerator {

    @Override
    public long[] generatePrimes(long start, long end) {
        // Validation
        if(!RangeValidator.validate(start, end, getStrategy())){
            return new long[0];
        }

        start=Math.max(start, 2L);
        int limit = (int)end;

        //flag for 2
        boolean includeTwo = (start == 2L);

        if (limit == 2) {
            return includeTwo ? new long[]{2L} : new long[0];
        }
        // Odd numbers inside limit
        int oddCount = (limit - 1) >>> 1;
        // 0-bit = prime, 1-bit = composite (avoids Arrays.fill pass)
        long[] isComposite = new long[(oddCount + 63) >>> 6];

        for (int p = 3; p <= limit / p; p += 2) {
            int pBit = (p - 3) >>> 1;
            if ((isComposite[pBit >>> 6] & (1L << pBit)) == 0L) {
                // Start marking at p * p; advancing by 2*p in integer space = advancing by p in bit space
                int startBit = (p * p - 3) >>> 1;
                for (int bit = startBit; bit < oddCount; bit += p) {
                    isComposite[bit >>> 6] |= (1L << bit);
                }
            }
        }
        // First odd >= Start
        int firstOdd = (int) ((start <= 3L) ? 3L : (start | 1L));
        int startBit = (firstOdd - 3) >>> 1;

        int cnt = includeTwo ? 1 : 0;
        for (int bit = startBit; bit < oddCount; bit++) {
            if ((isComposite[bit >>> 6] & (1L << bit)) == 0L) {
                cnt++;
            }
        }

        long[] primes = new long[cnt];
        cnt=0;
        if (includeTwo) {
            primes[cnt++] = 2L;
        }
        for (int bit = startBit; bit < oddCount; bit++) {
            if ((isComposite[bit >>> 6] & (1L << bit)) == 0L) {
                primes[cnt++] = (2L * bit) + 3L;
            }
        }
        return primes;

    }

    @Override
    public PrimeStrategy getStrategy() {
        return PrimeStrategy.BITSET_SIEVE;
    }
}

