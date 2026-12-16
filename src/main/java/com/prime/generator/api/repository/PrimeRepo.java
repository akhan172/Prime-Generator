package com.prime.generator.api.repository;

import com.prime.generator.api.entity.PrimeExecution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface PrimeRepo extends JpaRepository<PrimeExecution, Long> {
    Page<PrimeExecution> findAllByOrderByExecutedAtDescIdDesc(Pageable pageable);
}
