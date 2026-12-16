package com.prime.generator.api.config;

import com.prime.generator.engine.PrimeGeneratorRegistry;
import com.prime.generator.engine.PrimeRunner;
import com.prime.generator.engine.strategies.BitSetSieveOdd;
import com.prime.generator.engine.strategies.SegmentSieve;
import com.prime.generator.engine.strategies.SimpleSieve;
import com.prime.generator.engine.strategies.TrialDivisionStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class EngineConfig {
    @Bean
    public PrimeGeneratorRegistry primeGeneratorRegistry() {
        return new PrimeGeneratorRegistry(List.of(
                new TrialDivisionStrategy(),
                new SimpleSieve(),
                new SegmentSieve(),
                new BitSetSieveOdd()
        ));
    }


    @Bean
    public PrimeRunner primeRunner(PrimeGeneratorRegistry registry) {
        return new PrimeRunner(registry);
    }
}
