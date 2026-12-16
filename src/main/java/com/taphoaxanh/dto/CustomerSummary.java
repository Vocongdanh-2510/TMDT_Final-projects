package com.taphoaxanh.dto;

import java.time.LocalDateTime;

public class CustomerSummary {
    private String customerName;
    private String customerPhone;
    private String latestAddress;
    private long orderCount;
    private long totalSpent;
    private LocalDateTime lastOrderAt;

    public CustomerSummary(String customerName, String customerPhone, String latestAddress,
                           long orderCount, long totalSpent, LocalDateTime lastOrderAt) {
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.latestAddress = latestAddress;
        this.orderCount = orderCount;
        this.totalSpent = totalSpent;
        this.lastOrderAt = lastOrderAt;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public String getLatestAddress() {
        return latestAddress;
    }

    public long getOrderCount() {
        return orderCount;
    }

    public long getTotalSpent() {
        return totalSpent;
    }

    public LocalDateTime getLastOrderAt() {
        return lastOrderAt;
    }
}
