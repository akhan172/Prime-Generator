package com.prime.generator.engine;

import com.prime.generator.engine.strategies.BitSetSieveOdd;
import com.prime.generator.engine.strategies.SegmentSieve;
import com.prime.generator.engine.strategies.SimpleSieve;
import com.prime.generator.engine.strategies.TrialDivisionStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

public class PrimeGeneratorTests {
    private final PrimeGeneratorRegistry registry = new PrimeGeneratorRegistry(List.of(
            new TrialDivisionStrategy(),
            new SimpleSieve(),
            new SegmentSieve(),
            new BitSetSieveOdd()
    ));
    final PrimeRunner primeRunner= new PrimeRunner(registry);

    long start = 3;
    long end = 40000000;
    @Test
    void runnerTest(){
        PrimeResult pr = primeRunner.run(PrimeStrategy.TRIAL_DIVISION, start, end);
        System.out.println("------------------------------------------------------------------");
        System.out.println(pr.strategy());
        System.out.println(pr.count());
        System.out.println(pr.elapsed());


    }
    @Test
    void sieveRunnerTest(){
        PrimeResult pr = primeRunner.run(PrimeStrategy.SIMPLE_SIEVE, start, end);
        System.out.println("------------------------------------------------------------------");
        System.out.println(pr.strategy());
        System.out.println(pr.count());
        System.out.println(pr.elapsed());
        System.out.println("------------------------------------------------------------------");

    }
    @Test
    void segmentRunnerTest(){
        PrimeResult pr = primeRunner.run(PrimeStrategy.SEGMENT_SIEVE, start, end);
        System.out.println("Prime numbers in range "+start+" and "+end);
        System.out.println("------------------------------------------------------------------");
        System.out.println(pr.strategy());
        System.out.println(pr.count());
        System.out.println(pr.elapsed());
    }

    @Test
    void bitsetRunnerTest(){
        PrimeResult pr = primeRunner.run(PrimeStrategy.BITSET_SIEVE, start, end);
        System.out.println("Prime numbers in range "+start+" and "+end);
        System.out.println("------------------------------------------------------------------");
        System.out.println(pr.strategy());
        System.out.println(pr.count());
        System.out.println(pr.elapsed());
    }
}
