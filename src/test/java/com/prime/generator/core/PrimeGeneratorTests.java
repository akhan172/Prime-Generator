package com.prime.generator.core;

import com.prime.generator.core.strategies.SimpleSieve;
import com.prime.generator.core.strategies.TrialDivisionStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

public class PrimeGeneratorTests {
    private final PrimeGeneratorRegistry registry = new PrimeGeneratorRegistry(List.of(
            new TrialDivisionStrategy(),
            new SimpleSieve()
    ));
    final PrimeRunner primeRunner= new PrimeRunner(registry);


    @Test
    void runnerTest(){
        PrimeResult pr = primeRunner.run(PrimeStrategy.TRIAL_DIVISION, 100, 1000);
        System.out.println(pr.count());
        System.out.println(pr.elapsed());


    }
    @Test
    void sieveRunnerTest(){
        PrimeResult pr = primeRunner.run(PrimeStrategy.SIMPLE_SIEVE, 100, 1000);
        System.out.println(pr.count());
        System.out.println(pr.elapsed());


    }
}
