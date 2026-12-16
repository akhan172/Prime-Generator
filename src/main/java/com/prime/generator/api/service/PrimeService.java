package com.prime.generator.api.service;

import com.prime.generator.api.dto.PrimeRequest;
import com.prime.generator.api.dto.PrimeResponse;
import com.prime.generator.api.entity.PrimeExecution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PrimeService {
    public PrimeResponse generateAndRecord(PrimeRequest request);
    public Page<PrimeExecution> getExecutionHistory(Pageable pageable);
}
