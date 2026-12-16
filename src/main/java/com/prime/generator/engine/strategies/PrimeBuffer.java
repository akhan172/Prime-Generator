package com.prime.generator.engine.strategies;

import java.util.Arrays;

final class PrimeBuffer {
    private PrimeBuffer() { }

    //Max array size
    private static final int MAX_ARRAY_SIZE = Integer.MAX_VALUE - 8;

    static int estimateCap(long start, long end){
        long span = end-start+1;
        if(end<16L){
            return (int)span;
        }
        double estimate = (span/Math.log(end))*1.2+16;
        return (int) Math.min(span, Math.max(16L, (long)estimate));
    }

    static long[] growBuffer(long[] buffer){
        long doubled = (long) buffer.length * 2;
        int newLen = (int) Math.min(doubled, MAX_ARRAY_SIZE);
        if (newLen <= buffer.length) {
            throw new IllegalStateException("Prime count exceeds maximum array size");
        }
        buffer = Arrays.copyOf(buffer, newLen);
        return buffer;
    }
}
