package com.prime.generator.api.entity;

import com.prime.generator.engine.PrimeStrategy;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name="prime_executions", indexes = { //id as tie-breaker
        @Index(name ="idx_exec_executed_at", columnList = "executed_at, id")
})
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PrimeExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "executed_at", nullable = false, updatable = false)
    private Instant executedAt;

    @Column(name = "range_start", nullable = false, updatable = false)
    private long rangeStart;

    @Column(name = "range_end", nullable = false, updatable = false)
    private long rangeEnd;

    @Column(name = "elapsed_nanos", nullable = false, updatable = false)
    private long elapsedNanos;

    @Enumerated(EnumType.STRING)
    @Column(name = "algorithm", nullable = false, length = 32, updatable = false)
    private PrimeStrategy strategy;

    @Column(name = "primes_count", nullable = false, updatable = false)
    private int primesCount;
}
