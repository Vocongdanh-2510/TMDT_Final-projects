package com.taphoaxanh.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class CartItemRequest {

    @NotNull(message = "Thiếu mã sản phẩm")
    @Min(value = 1, message = "Mã sản phẩm không hợp lệ")
    private Long productId;

    @Min(value = 0, message = "Số lượng không được âm")
    @Max(value = 999, message = "Số lượng tối đa 999")
    private Integer quantity = 1;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
