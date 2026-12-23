package com.taphoaxanh.model;

import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    PENDING("Chờ xác nhận", "badge-pending"),
    SHIPPING("Đang giao", "badge-shipping"),
    COMPLETED("Hoàn thành", "badge-completed"),
    RETURN_REQUESTED("Chờ duyệt đổi trả", "badge-pending"),
    RETURNED("Đã hoàn trả", "badge-cancelled"),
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
     * PENDING          -> SHIPPING | CANCELLED
     * SHIPPING         -> COMPLETED | CANCELLED
     * COMPLETED        -> RETURN_REQUESTED
     * RETURN_REQUESTED -> RETURNED | COMPLETED (if return rejected)
     * CANCELLED        -> (terminal)
     * RETURNED         -> (terminal)
     */
    public Set<OrderStatus> allowedNextStatuses() {
        return switch (this) {
            case PENDING -> EnumSet.of(SHIPPING, CANCELLED);
            case SHIPPING -> EnumSet.of(COMPLETED, CANCELLED);
            case COMPLETED -> EnumSet.of(RETURN_REQUESTED);
            case RETURN_REQUESTED -> EnumSet.of(RETURNED, COMPLETED);
            case CANCELLED, RETURNED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        if (target == null) {
            return false;
        }
        return this == target || allowedNextStatuses().contains(target);
    }
}
