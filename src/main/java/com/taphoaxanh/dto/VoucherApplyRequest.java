package com.taphoaxanh.dto;

import com.taphoaxanh.model.DeliveryMethod;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class VoucherApplyRequest {

    @Size(max = 40, message = "Mã giảm giá tối đa 40 ký tự")
    private String code = "";

    private DeliveryMethod deliveryMethod = DeliveryMethod.STANDARD;

    @Min(value = 0, message = "Số Xu không được âm")
    private long xuToUse = 0L;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public DeliveryMethod getDeliveryMethod() {
        return deliveryMethod != null ? deliveryMethod : DeliveryMethod.STANDARD;
    }

    public void setDeliveryMethod(DeliveryMethod deliveryMethod) {
        this.deliveryMethod = deliveryMethod;
    }

    public long getXuToUse() {
        return Math.max(0L, xuToUse);
    }

    public void setXuToUse(long xuToUse) {
        this.xuToUse = xuToUse;
    }
}
