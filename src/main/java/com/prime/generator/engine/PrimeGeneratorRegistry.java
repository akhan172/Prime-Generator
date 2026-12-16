package com.prime.generator.engine;

import com.prime.generator.engine.strategies.SegmentSieve;
import com.prime.generator.engine.strategies.SimpleSieve;
import com.prime.generator.engine.strategies.TrialDivisionStrategy;

import java.util.*;

public class PrimeGeneratorRegistry {
    private final Map<PrimeStrategy, PrimeGenerator> generatorMap;

    // No Arg Constructor
    public PrimeGeneratorRegistry(){
        this(List.of(
                new TrialDivisionStrategy(),
                new SegmentSieve(),
                new SimpleSieve()
        ));
    }

    public PrimeGeneratorRegistry(Collection<? extends PrimeGenerator> avlGenerators) {

        Objects.requireNonNull(avlGenerators, "Available Generators must not be null");

        EnumMap<PrimeStrategy, PrimeGenerator> registry = new EnumMap<>(PrimeStrategy.class);

        for(PrimeGenerator generator:avlGenerators){

            Objects.requireNonNull(generator, "generator must not be null");

            PrimeStrategy strategy = Objects.requireNonNull(generator.getStrategy(),
                    "Generator strategy must not be null");

            PrimeGenerator previous = registry.putIfAbsent(strategy, generator);
            if(previous != null){
                throw new IllegalArgumentException("Duplicate generator is registered for strategy "+strategy);
            }

        }
        this.generatorMap=Map.copyOf(registry);

    }

    public PrimeGenerator get(PrimeStrategy strategy){
        Objects.requireNonNull(strategy, "Strategy must not be null");

        PrimeGenerator generator = generatorMap.get(strategy);
        if(generator==null){
            throw new IllegalStateException("No generator registered for "+strategy);
        }
        return generator;
    }
}
