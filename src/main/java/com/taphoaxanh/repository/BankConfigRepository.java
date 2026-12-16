package com.taphoaxanh.repository;

import com.taphoaxanh.model.BankConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankConfigRepository extends JpaRepository<BankConfig, Long> {
    Optional<BankConfig> findFirstByOrderByIdAsc();
}
