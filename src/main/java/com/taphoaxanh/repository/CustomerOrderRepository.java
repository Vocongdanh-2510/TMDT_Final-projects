package com.taphoaxanh.repository;

import com.taphoaxanh.dto.CustomerSummary;
import com.taphoaxanh.model.CustomerOrder;
import com.taphoaxanh.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {

    List<CustomerOrder> findAllByOrderByCreatedAtDesc();

    List<CustomerOrder> findTop6ByOrderByCreatedAtDesc();

    List<CustomerOrder> findByStatusOrderByCreatedAtDesc(OrderStatus status);

    Optional<CustomerOrder> findByOrderCodeIgnoreCase(String orderCode);

    Optional<CustomerOrder> findByOrderCodeIgnoreCaseAndCustomerPhone(String orderCode, String customerPhone);

    List<CustomerOrder> findByCustomerPhoneOrderByCreatedAtDesc(String customerPhone);

    long countByStatus(OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM CustomerOrder o WHERE o.status = :status")
    long sumTotalAmountByStatus(@Param("status") OrderStatus status);

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM CustomerOrder o
            WHERE o.status NOT IN (com.taphoaxanh.model.OrderStatus.CANCELLED, com.taphoaxanh.model.OrderStatus.RETURNED)
            """)
    long sumTotalActiveRevenue();

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM CustomerOrder o
            WHERE o.status NOT IN (com.taphoaxanh.model.OrderStatus.CANCELLED, com.taphoaxanh.model.OrderStatus.RETURNED)
              AND o.createdAt >= :start AND o.createdAt < :end
            """)
    long sumActiveRevenueBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT new com.taphoaxanh.dto.CustomerSummary(
                MAX(o.customerName),
                o.customerPhone,
                MAX(o.customerAddress),
                COUNT(o.id),
                COALESCE(SUM(CASE WHEN o.status NOT IN (com.taphoaxanh.model.OrderStatus.CANCELLED, com.taphoaxanh.model.OrderStatus.RETURNED) THEN o.totalAmount ELSE 0 END), 0),
                MAX(o.createdAt)
            )
            FROM CustomerOrder o
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(o.customerName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(o.customerPhone) LIKE LOWER(CONCAT('%', :keyword, '%')))
            GROUP BY o.customerPhone
            ORDER BY MAX(o.createdAt) DESC
            """)
    List<CustomerSummary> findCustomerSummaries(@Param("keyword") String keyword);
}
