package com.taphoaxanh.repository;

import com.taphoaxanh.model.XuTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface XuTransactionRepository extends JpaRepository<XuTransaction, Long> {
    List<XuTransaction> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
