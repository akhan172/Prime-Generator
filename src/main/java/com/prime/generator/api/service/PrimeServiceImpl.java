package com.prime.generator.api.service;

import com.prime.generator.api.dto.PrimeRequest;
import com.prime.generator.api.dto.PrimeResponse;
import com.prime.generator.api.entity.PrimeExecution;
import com.prime.generator.api.repository.PrimeRepo;
import com.prime.generator.core.PrimeResult;
import com.prime.generator.core.PrimeRunner;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.print.Pageable;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PrimeServiceImpl implements PrimeService{

    private final PrimeRunner primeRunner;
    private final PrimeRepo executionRepository;

    @Override
    public PrimeResponse generateAndRecord(PrimeRequest request) {

        Instant executedAt = Instant.now();

        PrimeResult result = primeRunner.run(
                request.effectiveStrategy(),
                request.start(),
                request.end()
        );

        PrimeExecution execution = PrimeExecution.builder()
                .executedAt(executedAt)
                .rangeStart(result.start())
                .rangeEnd(result.end())
                .elapsedNanos(result.elapsed().toNanos())
                .algorithm(result.strategy())
                .primesCount(result.count())
                .build();

        executionRepository.save(execution);

        return PrimeResponse.from(result, executedAt);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PrimeExecution> getExecutionHistory(org.springframework.data.domain.Pageable pageable) {
        return executionRepository.findAllByOrderByExecutedAtDesc(pageable);

    }
}
