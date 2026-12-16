package com.prime.generator.api.service;

import com.prime.generator.api.dto.PrimeRequest;
import com.prime.generator.api.dto.PrimeResponse;
import com.prime.generator.api.entity.PrimeExecution;

import java.util.List;

public interface PrimeService {
    public PrimeResponse generateAndRecord(PrimeRequest request);
    public List<PrimeExecution> getExecutionHistory();
}
