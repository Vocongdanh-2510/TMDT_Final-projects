package com.taphoaxanh.model;

public enum PaymentStatus {
    UNPAID("Chưa thanh toán", "badge-pending"),
    PAID("Đã thanh toán", "badge-completed"),
    REFUNDED("Đã hoàn tiền", "badge-cancelled");

    private final String label;
    private final String cssClass;

    PaymentStatus(String label, String cssClass) {
        this.label = label;
        this.cssClass = cssClass;
    }

    public String getLabel() {
        return label;
    }

    public String getCssClass() {
        return cssClass;
    }
}
