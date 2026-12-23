package com.taphoaxanh.model;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "vouchers")
public class Voucher {

    public enum DiscountType {
        FIXED("Giảm tiền trực tiếp (VNĐ)"),
        PERCENT("Giảm theo phần trăm (%)");

        private final String label;

        DiscountType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DiscountType discountType = DiscountType.FIXED;

    @Column(nullable = false)
    private long discountValue;

    @Column(nullable = false)
    private long minOrderAmount = 0;

    private Long maxDiscountAmount;

    @Column(nullable = false)
    private int usageLimit = 100;

    @Column(nullable = false)
    private int usedCount = 0;

    private LocalDate startDate;

    private LocalDate expiryDate;

    private Integer maxUsagePerCustomer = 1;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private Long version = 0L;

    public Voucher() {
    }

    public boolean isNotStarted() {
        return startDate != null && LocalDate.now().isBefore(startDate);
    }

    public boolean isExpired() {
        return expiryDate != null && LocalDate.now().isAfter(expiryDate);
    }

    public boolean isExhausted() {
        return usageLimit > 0 && usedCount >= usageLimit;
    }

    public long calculateDiscount(long orderSubtotal) {
        if (orderSubtotal < minOrderAmount) {
            return 0;
        }
        long discount;
        if (discountType == DiscountType.PERCENT) {
            discount = Math.round(orderSubtotal * (discountValue / 100.0));
            if (maxDiscountAmount != null && maxDiscountAmount > 0) {
                discount = Math.min(discount, maxDiscountAmount);
            }
        } else {
            discount = discountValue;
        }
        return Math.min(discount, orderSubtotal);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public long getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(long discountValue) {
        this.discountValue = discountValue;
    }

    public long getMinOrderAmount() {
        return minOrderAmount;
    }

    public void setMinOrderAmount(long minOrderAmount) {
        this.minOrderAmount = minOrderAmount;
    }

    public Long getMaxDiscountAmount() {
        return maxDiscountAmount;
    }

    public void setMaxDiscountAmount(Long maxDiscountAmount) {
        this.maxDiscountAmount = maxDiscountAmount;
    }

    public int getUsageLimit() {
        return usageLimit;
    }

    public void setUsageLimit(int usageLimit) {
        this.usageLimit = usageLimit;
    }

    public int getUsedCount() {
        return usedCount;
    }

    public void setUsedCount(int usedCount) {
        this.usedCount = usedCount;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public Integer getMaxUsagePerCustomer() {
        return maxUsagePerCustomer;
    }

    public int getMaxUsagePerCustomerValue() {
        return maxUsagePerCustomer != null && maxUsagePerCustomer > 0 ? maxUsagePerCustomer : 1;
    }

    public void setMaxUsagePerCustomer(Integer maxUsagePerCustomer) {
        this.maxUsagePerCustomer = maxUsagePerCustomer;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
