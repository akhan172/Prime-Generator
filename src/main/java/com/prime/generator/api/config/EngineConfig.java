package com.prime.generator.api.config;

import com.prime.generator.core.PrimeGeneratorRegistry;
import com.prime.generator.core.PrimeRunner;
import com.prime.generator.core.strategies.SegmentSieve;
import com.prime.generator.core.strategies.SimpleSieve;
import com.prime.generator.core.strategies.TrialDivisionStrategy;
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
                new SegmentSieve()
        ));
    }


    @Bean
    public PrimeRunner primeRunner(PrimeGeneratorRegistry registry) {
        return new PrimeRunner(registry);
    }
}
