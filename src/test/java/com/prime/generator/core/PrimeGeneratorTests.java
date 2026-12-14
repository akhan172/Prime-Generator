package com.prime.generator.core;

import com.prime.generator.core.strategies.SegmentSieve;
import com.prime.generator.core.strategies.SimpleSieve;
import com.prime.generator.core.strategies.TrialDivisionStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

public class PrimeGeneratorTests {
    private final PrimeGeneratorRegistry registry = new PrimeGeneratorRegistry(List.of(
            new TrialDivisionStrategy(),
            new SimpleSieve(),
            new SegmentSieve()
    ));
    final PrimeRunner primeRunner= new PrimeRunner(registry);

    long start = 999_000L;
    long end = 1000_000L;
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
}
