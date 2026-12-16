package com.taphoaxanh.repository;

import com.taphoaxanh.model.CustomerOrder;
import com.taphoaxanh.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {

    List<CustomerOrder> findAllByOrderByCreatedAtDesc();

    List<CustomerOrder> findByStatusOrderByCreatedAtDesc(OrderStatus status);

    Optional<CustomerOrder> findByOrderCodeIgnoreCase(String orderCode);

    List<CustomerOrder> findByCustomerPhoneOrderByCreatedAtDesc(String customerPhone);

    long countByStatus(OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM CustomerOrder o WHERE o.status = :status")
    long sumTotalAmountByStatus(@Param("status") OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM CustomerOrder o WHERE o.status <> com.taphoaxanh.model.OrderStatus.CANCELLED")
    long sumTotalActiveRevenue();
}
