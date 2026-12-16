package com.prime.generator.api.service;

import com.prime.generator.api.dto.PagedResponse;
import com.prime.generator.api.dto.PrimeExecutionDto;
import com.prime.generator.api.dto.PrimeRequest;
import com.prime.generator.api.dto.PrimeResponse;
import org.springframework.data.domain.Pageable;

public interface PrimeService {
    public PrimeResponse generateAndRecord(PrimeRequest request);
    public PagedResponse<PrimeExecutionDto> getExecutionHistory(Pageable pageable);
}
