package com.taphoaxanh.dto;

public class CartItem {
    private Long productId;
    private String productName;
    private String unit;
    private String imageUrl;
    private long unitPrice;
    private int quantity;
    private int maxStock;

    public CartItem() {
    }

    public CartItem(Long productId, String productName, String unit, String imageUrl,
                    long unitPrice, int quantity, int maxStock) {
        this.productId = productId;
        this.productName = productName;
        this.unit = unit;
        this.imageUrl = imageUrl;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.maxStock = maxStock;
    }

    public long getSubtotal() {
        return unitPrice * quantity;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public long getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(long unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getMaxStock() {
        return maxStock;
    }

    public void setMaxStock(int maxStock) {
        this.maxStock = maxStock;
    }
}
