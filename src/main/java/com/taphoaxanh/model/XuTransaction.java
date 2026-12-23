package com.taphoaxanh.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "xu_transactions")
public class XuTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false, length = 30)
    private String type; // CHECKIN, ORDER_REWARD, ORDER_SPEND, REFUND

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public XuTransaction() {
    }

    public XuTransaction(Long customerId, long amount, String type, String description) {
        this.customerId = customerId;
        this.amount = amount;
        this.type = type;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public long getAmount() {
        return amount;
    }

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
