package com.taphoaxanh.repository;

import com.taphoaxanh.model.Voucher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {
    Optional<Voucher> findByCodeIgnoreCase(String code);
    List<Voucher> findAllByOrderByIdDesc();
    List<Voucher> findByActiveTrueOrderByIdDesc();

    /**
     * Atomic conditional voucher usage increment to prevent double-use on the last remaining quota.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Voucher v SET v.usedCount = v.usedCount + 1 WHERE v.id = :id AND v.active = true AND (v.usageLimit <= 0 OR v.usedCount < v.usageLimit)")
    int incrementUsedCountIfAvailable(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Voucher v SET v.usedCount = v.usedCount - 1 WHERE UPPER(v.code) = UPPER(:code) AND v.usedCount > 0")
    int decrementUsedCountByCode(@Param("code") String code);
}
