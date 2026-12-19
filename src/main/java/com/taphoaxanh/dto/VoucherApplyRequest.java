package com.taphoaxanh.dto;

import jakarta.validation.constraints.Size;

public class VoucherApplyRequest {

    @Size(max = 40, message = "Mã giảm giá tối đa 40 ký tự")
    private String code = "";

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
