package com.prime.generator.api.controller;

import com.prime.generator.api.dto.PrimeRequest;
import com.prime.generator.api.dto.PrimeResponse;
import com.prime.generator.api.entity.PrimeExecution;
import com.prime.generator.api.service.PrimeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/primes")
@RequiredArgsConstructor
public class PrimeController {

    private final PrimeService primeService;

    @PostMapping
    public ResponseEntity<PrimeResponse> generatePrimes(@Valid @RequestBody PrimeRequest request) {
        PrimeResponse response = primeService.generateAndRecord(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<PrimeExecution>> getExecutionHistory() {
        return ResponseEntity.ok(primeService.getExecutionHistory());
    }
}
