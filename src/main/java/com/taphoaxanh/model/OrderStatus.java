package com.taphoaxanh.model;

public enum OrderStatus {
    PENDING("Chờ xác nhận", "badge-pending"),
    SHIPPING("Đang giao", "badge-shipping"),
    COMPLETED("Hoàn thành", "badge-completed"),
    CANCELLED("Đã hủy", "badge-cancelled");

    private final String label;
    private final String cssClass;

    OrderStatus(String label, String cssClass) {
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
