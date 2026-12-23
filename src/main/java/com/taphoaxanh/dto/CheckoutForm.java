package com.taphoaxanh.dto;

import com.taphoaxanh.model.DeliveryMethod;
import com.taphoaxanh.model.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class CheckoutForm {

    @NotBlank(message = "Vui lòng nhập họ và tên người nhận")
    private String customerName;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^[0-9+\\s.-]{9,15}$", message = "Số điện thoại không hợp lệ (9-15 chữ số)")
    private String customerPhone;

    @NotBlank(message = "Vui lòng nhập địa chỉ giao hàng")
    private String customerAddress;

    private String note;

    private String voucherCode;

    private DeliveryMethod deliveryMethod = DeliveryMethod.STANDARD;

    private long xuToUse = 0L;

    private PaymentMethod paymentMethod = PaymentMethod.COD;

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getCustomerAddress() {
        return customerAddress;
    }

    public void setCustomerAddress(String customerAddress) {
        this.customerAddress = customerAddress;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getVoucherCode() {
        return voucherCode;
    }

    public void setVoucherCode(String voucherCode) {
        this.voucherCode = voucherCode;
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

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
