package com.prime.generator.api.service.impl;

import com.prime.generator.api.config.PrimeResilienceProperties;
import com.prime.generator.api.dto.PagedResponse;
import com.prime.generator.api.dto.PrimeExecutionDto;
import com.prime.generator.api.dto.PrimeRequest;
import com.prime.generator.api.dto.PrimeResponse;
import com.prime.generator.api.entity.PrimeExecution;
import com.prime.generator.api.exception.ServerBusyException;
import com.prime.generator.api.repository.PrimeRepo;
import com.prime.generator.api.service.LaneClassifier;
import com.prime.generator.api.service.PrimeService;
import com.prime.generator.engine.PrimeResult;
import com.prime.generator.engine.PrimeRunner;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;
import io.micrometer.core.instrument.Counter;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class PrimeServiceImpl implements PrimeService {

    private final PrimeRunner primeRunner;
    private final PrimeRepo executionRepository;

    private final PrimeResilienceProperties properties;
    private final LaneClassifier laneClassifier;

    private final Semaphore fastLaneBulkhead;
    private final Semaphore heavyLaneBulkhead;

    private final Counter fastLaneRejectedCounter;
    private final Counter heavyLaneRejectedCounter;
    private final Counter dbFailureCounter;

    public PrimeServiceImpl(
            PrimeRunner primeRunner,
            PrimeRepo executionRepository,
            PrimeResilienceProperties properties,
            LaneClassifier laneClassifier,
            MeterRegistry meterRegistry
    ) {
        this.primeRunner = primeRunner;
        this.executionRepository = executionRepository;
        this.properties = properties;
        this.laneClassifier = laneClassifier;

        // fair = true is completely safe here because every permit in a lane has uniform cost (1 permit)
        this.fastLaneBulkhead = new Semaphore(properties.fastLane().maxConcurrent(), true);
        this.heavyLaneBulkhead = new Semaphore(properties.heavyLane().maxConcurrent(), true);

        this.fastLaneRejectedCounter = Counter.builder("prime.bulkhead.rejected")
                .tag("lane", "fast")
                .description("Requests rejected due to fast-lane saturation")
                .register(meterRegistry);
        this.heavyLaneRejectedCounter = Counter.builder("prime.bulkhead.rejected")
                .tag("lane", "heavy")
                .description("Requests rejected due to heavy-lane saturation")
                .register(meterRegistry);
        this.dbFailureCounter = Counter.builder("prime.db.persistence.failures")
                .description("Prime executions that failed best-effort database persistence")
                .register(meterRegistry);
    }
    @Override
    public PrimeResponse generateAndRecord(PrimeRequest request) {
       Instant executedAt = Instant.now();
       PrimeResult result = generateWithPermit(request);
       persistBestEffort(executedAt, result);
       return PrimeResponse.from(result, executedAt);
    }
    private PrimeResult generateWithPermit(PrimeRequest request){
        //checking for lightweight req
        boolean lightWeight = laneClassifier.isLightWeight(request);

        //choosing the semaphore, timeout and counter
        Semaphore bulkhead = lightWeight?fastLaneBulkhead:heavyLaneBulkhead;
        Duration timeout = lightWeight? properties.fastLane().acquireTimeout() : properties.heavyLane().acquireTimeout();
        Counter rejectedCount = lightWeight? fastLaneRejectedCounter : heavyLaneRejectedCounter;

        //acquiring
        boolean acquired = false;
        try {
            acquired = bulkhead.tryAcquire(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if(!acquired){
                rejectedCount.increment();
                throw new ServerBusyException(properties.retryAfterSeconds());
            }

            return primeRunner.run(
                    request.effectiveStrategy(),
                    request.start(),
                    request.end()
            );
        }catch (InterruptedException ie){
            Thread.currentThread().interrupt();
            throw new ServerBusyException(properties.retryAfterSeconds());
        }finally {
            if(acquired){
                bulkhead.release();
            }
        }
    }
    private void persistBestEffort(Instant executedAt, PrimeResult result) {
        PrimeExecution execution = PrimeExecution.builder()
                .executedAt(executedAt)
                .rangeStart(result.start())
                .rangeEnd(result.end())
                .elapsedNanos(result.elapsed().toNanos())
                .strategy(result.strategy())
                .primesCount(result.count())
                .build();

        try {
            executionRepository.save(execution);
        } catch (DataAccessException | TransactionException ex) {
            dbFailureCounter.increment();
            log.error(
                    "Best-effort DB persistence failed: executedAt={}, range=[{}, {}], strategy={}, count={}",
                    execution.getExecutedAt(),
                    execution.getRangeStart(),
                    execution.getRangeEnd(),
                    execution.getStrategy(),
                    execution.getPrimesCount(),
                    ex
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PrimeExecutionDto> getExecutionHistory(Pageable pageable) {
       Page<PrimeExecutionDto> page= executionRepository.
               findAllByOrderByExecutedAtDescIdDesc(pageable)
               .map(PrimeExecutionDto::from);
       return PagedResponse.from(page);

    }
}
