package com.prime.generator.api.service;

import com.prime.generator.api.config.PrimeResilienceProperties;
import com.prime.generator.api.dto.PrimeRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LaneClassifier {

    private final PrimeResilienceProperties properties;

    public boolean isLightWeight(PrimeRequest primeRequest){
        long start = primeRequest.start();
        long end = primeRequest.end();

        if(end<start){
            return true;
            //fastlane so instant rejection
        }
        long span = end-start+1;

        long maxEnd = properties.lightweightMaxEnd();;
        boolean isNarrow = span<=properties.lightweightMaxRange();

        return switch (primeRequest.effectiveStrategy()){
            // Memory is boolean[end + 1], independent of start and width.
            case SIMPLE_SIEVE -> end <= maxEnd;

            // Every call builds a base sieve of size sqrt(end), however narrow the window is.
            case SEGMENT_SIEVE -> isNarrow && end / maxEnd <= maxEnd;

            // Memory is long[(end / 2) / 64]
            case BITSET_SIEVE -> end <= maxEnd * 16L;

            // CPU-bound, cost is about span * sqrt(end); memory is negligible.
            case TRIAL_DIVISION -> isNarrow && end <= maxEnd;

        };

    }
}
