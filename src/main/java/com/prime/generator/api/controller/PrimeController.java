package com.prime.generator.api.controller;

import com.prime.generator.api.dto.PagedResponse;
import com.prime.generator.api.dto.PrimeExecutionDto;
import com.prime.generator.api.dto.PrimeRequest;
import com.prime.generator.api.dto.PrimeResponse;
import com.prime.generator.api.entity.PrimeExecution;
import com.prime.generator.api.service.PrimeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/primes")
@RequiredArgsConstructor
@Validated
public class PrimeController {

    private final PrimeService primeService;
    private static final int PAGE_SIZE = 20;

    @PostMapping
    public ResponseEntity<PrimeResponse> generatePrimes(@Valid @RequestBody PrimeRequest request) {
        PrimeResponse response = primeService.generateAndRecord(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    public ResponseEntity<PagedResponse<PrimeExecutionDto>> getExecutionHistory(
            @RequestParam(defaultValue = "0") @Min(0) int page) {
        //Fixed the page size
        Pageable pageable = PageRequest.of(page, PAGE_SIZE);
        return ResponseEntity.ok(primeService.getExecutionHistory(pageable));
    }
}
