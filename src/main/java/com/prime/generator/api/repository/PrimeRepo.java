package com.prime.generator.api.repository;

import com.prime.generator.api.entity.PrimeExecution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrimeRepo extends JpaRepository<PrimeExecution, Long> {
    List<PrimeExecution> findAllByOrderByExecutedAtDesc();
}
