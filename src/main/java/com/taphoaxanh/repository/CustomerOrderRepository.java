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

    List<CustomerOrder> findByShipperIdOrderByCreatedAtDesc(Long shipperId);

    long countByShipperIdAndStatus(Long shipperId, OrderStatus status);

    long countByStatus(OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM CustomerOrder o WHERE o.status = :status")
    long sumTotalAmountByStatus(@Param("status") OrderStatus status);

    @Query("""
            SELECT COUNT(o) FROM CustomerOrder o
            WHERE o.customerPhone = :phone
              AND UPPER(o.voucherCode) = UPPER(:voucherCode)
              AND o.status <> com.taphoaxanh.model.OrderStatus.CANCELLED
            """)
    long countActiveOrdersByPhoneAndVoucher(@Param("phone") String phone, @Param("voucherCode") String voucherCode);

    @Query("""
            SELECT CASE WHEN COUNT(i) > 0 THEN true ELSE false END
            FROM OrderItem i
            WHERE i.order.customerPhone = :phone
              AND i.order.status = com.taphoaxanh.model.OrderStatus.COMPLETED
              AND i.product.id = :productId
            """)
    boolean existsCompletedOrderWithProduct(@Param("phone") String phone, @Param("productId") Long productId);

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM CustomerOrder o
            WHERE o.paymentStatus = com.taphoaxanh.model.PaymentStatus.PAID
              AND o.status NOT IN (com.taphoaxanh.model.OrderStatus.CANCELLED, com.taphoaxanh.model.OrderStatus.RETURNED)
            """)
    long sumPaidRevenue();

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
