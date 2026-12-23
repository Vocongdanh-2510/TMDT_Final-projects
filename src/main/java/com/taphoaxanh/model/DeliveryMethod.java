package com.taphoaxanh.model;

public enum DeliveryMethod {
    STANDARD("Giao tiêu chuẩn (1–2 ngày)", 15000L, "Miễn phí cho đơn từ 200.000₫"),
    EXPRESS("Giao hỏa tốc (Trong 2 giờ)", 30000L, "Shipper nội bộ giao nhanh tận cửa");

    private final String label;
    private final long baseFee;
    private final String description;

    DeliveryMethod(String label, long baseFee, String description) {
        this.label = label;
        this.baseFee = baseFee;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public long getBaseFee() {
        return baseFee;
    }

    public String getDescription() {
        return description;
    }

    public long calculateFee(long orderSubtotal) {
        if (this == STANDARD && orderSubtotal >= 200000L) {
            return 0L;
        }
        return baseFee;
    }
}
