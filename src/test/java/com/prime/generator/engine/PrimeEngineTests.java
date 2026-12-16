package com.prime.generator.engine;

import com.prime.generator.engine.exceptions.InvalidRangeException;
import com.prime.generator.engine.strategies.BitSetSieveOdd;
import com.prime.generator.engine.strategies.SegmentSieve;
import com.prime.generator.engine.strategies.SimpleSieve;
import com.prime.generator.engine.strategies.TrialDivisionStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


class PrimeEngineTest {

    private final PrimeGeneratorRegistry registry = new PrimeGeneratorRegistry(List.of(
            new TrialDivisionStrategy(),
            new SimpleSieve(),
            new BitSetSieveOdd(),
            new SegmentSieve()));

    // ------------Source of truth to test against-------
    private static boolean naiveIsPrime(long n) {
        if (n < 2) return false;
        for (long d = 2; d <= n/d; d++) {
            if (n % d == 0) return false;
        }
        return true;
    }

    // ------------Source of truth-----------------------
    private static long[] naive(long a, long b) {
        return java.util.stream.LongStream.rangeClosed(a, b)
                .filter(PrimeEngineTest::naiveIsPrime)
                .toArray();
    }

    private long[] run(PrimeStrategy strategy, long a, long b) {
        return registry.get(strategy).generatePrimes(a, b);
    }

    // ------------------------------------------- 1. exhaustive small ranges

    /** Every (a, b) with -5 <= a <= b <= 200: catches boundary bugs such as [1,3] or [0,0]. */
    @ParameterizedTest
    @EnumSource(PrimeStrategy.class)
    void matchForAllSmallRanges(PrimeStrategy strategy) {
        for (int a = -5; a <= 200; a++) {
            for (int b = a; b <= 200; b++) {
                assertArrayEquals(naive(a, b), run(strategy, a, b),
                        strategy + " [" + a + "," + b + "]");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(PrimeStrategy.class)
    void briefExample(PrimeStrategy strategy) {
        assertArrayEquals(new long[]{2, 3, 5, 7}, run(strategy, 1, 10));
    }

    @ParameterizedTest
    @EnumSource(PrimeStrategy.class)
    void rangesWithNoPrimesReturnEmptyArray(PrimeStrategy strategy) {
        assertEquals(0, run(strategy, 0, 0).length);
        assertEquals(0, run(strategy, 1, 1).length);
        assertEquals(0, run(strategy, -100, 1).length);
        assertEquals(0, run(strategy, 24, 28).length);
    }

    // --------------------------------------------------- 2. known counts

    @ParameterizedTest
    @CsvSource({"100, 25", "100000, 9592", "1000000, 78498"})
    void knownCountsOnAllStrategies(long upTo, int expected) {
        for (PrimeStrategy s : PrimeStrategy.values()) {
            assertEquals(expected, run(s, 1, upTo).length, s + " pi(" + upTo + ")");
        }
    }

    /** Trial division is capped at 10^7 end / 10^6 span, so only the sieves run this. */
    @ParameterizedTest
    @EnumSource(value = PrimeStrategy.class, names = {"SIMPLE_SIEVE","BITSET_SIEVE", "SEGMENT_SIEVE"})
    void knownCountAtTenMillion(PrimeStrategy strategy) {
        assertEquals(664_579, run(strategy, 1, 10_000_000).length);
    }

    // ---------------------------------------------- 3. limits and tricky ranges

    @ParameterizedTest
    @EnumSource(PrimeStrategy.class)
    void reversedRangeIsRejected(PrimeStrategy strategy) {
        assertThrows(InvalidRangeException.class, () -> run(strategy, 10, 1));
        // Rejected even when end < 2, i.e. before the "nothing to generate" shortcut.
        assertThrows(InvalidRangeException.class, () -> run(strategy, 1, -5));
    }

    @Test
    void trialDivisionEndCap() {
        long[] primes = assertDoesNotThrow(
                () -> run(PrimeStrategy.TRIAL_DIVISION, 9_000_001, 10_000_000));
        assertTrue(primes.length > 0);
        assertTrue(primes[primes.length - 1] <= 10_000_000);

        assertThrows(InvalidRangeException.class,
                () -> run(PrimeStrategy.TRIAL_DIVISION, 9_999_999, 10_000_001));
    }

    @Test
    void trialDivisionSpanCap() {
        // Span exactly 10^6 is allowed, 10^6 + 1 is not.
        assertDoesNotThrow(() -> run(PrimeStrategy.TRIAL_DIVISION, 1_000_000, 1_999_999));
        assertThrows(InvalidRangeException.class,
                () -> run(PrimeStrategy.TRIAL_DIVISION, 1_000_000, 2_000_000));
    }

    @Test
    void simpleSieveEndCap() {
        // Only the rejected side is run: accepting 10^8 would allocate ~100 MB.
        assertThrows(InvalidRangeException.class,
                () -> run(PrimeStrategy.SIMPLE_SIEVE, 100_000_000, 100_000_001));
    }

    @Test
    void bitSetSieveEndCap() {
        // Only the rejected side is run: accepting 5 * 10^8 would allocate ~242 MB.
        assertThrows(InvalidRangeException.class,
                () -> run(PrimeStrategy.BITSET_SIEVE, 500_000_000L, 500_000_001L));
    }

    @Test
    void bitSetSieveWordBoundaries() {
        // Odd indices 63 and 64 straddle the 64-bit long word boundary (2*63+3 = 129, 2*64+3 = 131)
        assertArrayEquals(naive(125, 135), run(PrimeStrategy.BITSET_SIEVE, 125, 135));
        assertArrayEquals(naive(2, 131), run(PrimeStrategy.BITSET_SIEVE, 2, 131));
    }

    @Test
    void segmentSieveSpanCap() {
        // Span exactly 10^7 is allowed, 10^7 + 1 is not.
        assertEquals(664_579, run(PrimeStrategy.SEGMENT_SIEVE, 1, 10_000_000).length);
        assertThrows(InvalidRangeException.class,
                () -> run(PrimeStrategy.SEGMENT_SIEVE, 2, 10_000_002));
    }

    @Test
    void segmentSieveEndCap() {
        assertThrows(InvalidRangeException.class,
                () -> run(PrimeStrategy.SEGMENT_SIEVE, 10_000_000_000_000_000L,
                        10_000_000_000_000_001L));
    }

    @ParameterizedTest
    @EnumSource(PrimeStrategy.class)
    void windowAroundOneMillion(PrimeStrategy strategy) {
        long[] expected = naive(999_990, 1_000_010);
        assertArrayEquals(expected, run(strategy, 999_990, 1_000_010));
        assertArrayEquals(new long[]{1_000_003}, expected); // sanity-check the oracle itself
    }

    // ------------------------------------------- 4. segment boundaries

    /** Spans larger than SEG_SIEVE's 10^6 segment: several segments, last one partial. */
    @Test
    void segmentSieveMatchesSimpleSieveAcrossSegments() {
        long[][] ranges = {
                {5, 2_000_005},            // 2 full segments + a partial one
                {2, 1_000_001},            // exactly one full segment, plus one number
                {2, 1_000_002},            // second segment has two numbers
                {1_000_000, 3_000_000},    // start not near zero, segment edges at 1e6 + k
                {999_999, 1_000_001},      // straddles the first segment edge of a fresh run
        };
        for (long[] r : ranges) {
            assertArrayEquals(run(PrimeStrategy.SIMPLE_SIEVE, r[0], r[1]),
                    run(PrimeStrategy.SEGMENT_SIEVE, r[0], r[1]),
                    "[" + r[0] + "," + r[1] + "]");
        }
    }

    /** High values, where the base primes matter; the oracle is cheap on a small window. */
    @Test
    void segmentSieveAtHighValues() {
        long a = 1_000_000_000_000L;
        long b = a + 2_000;
        assertArrayEquals(naive(a, b), run(PrimeStrategy.SEGMENT_SIEVE, a, b));
    }

    /** Perfect squares of primes must be marked composite (the p*p start in the marking loop). */
    @ParameterizedTest
    @EnumSource(PrimeStrategy.class)
    void primeSquaresAreNotPrime(PrimeStrategy strategy) {
        long[] primes = run(strategy, 1, 1_000);
        for (long p : new long[]{2, 3, 5, 7, 11, 13, 29, 31}) {
            assertFalse(java.util.Arrays.stream(primes).anyMatch(x -> x == p * p),
                    strategy + " lists " + (p * p));
        }
    }
}