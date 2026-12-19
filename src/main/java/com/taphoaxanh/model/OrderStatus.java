package com.taphoaxanh.model;

import java.util.EnumSet;
import java.util.Set;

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

    /**
     * Explicit Order State Machine transitions:
     * PENDING   -> SHIPPING | CANCELLED
     * SHIPPING  -> COMPLETED | CANCELLED
     * COMPLETED -> (terminal)
     * CANCELLED -> (terminal)
     */
    public Set<OrderStatus> allowedNextStatuses() {
        return switch (this) {
            case PENDING -> EnumSet.of(SHIPPING, CANCELLED);
            case SHIPPING -> EnumSet.of(COMPLETED, CANCELLED);
            case COMPLETED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        if (target == null) {
            return false;
        }
        return this == target || allowedNextStatuses().contains(target);
    }
}
