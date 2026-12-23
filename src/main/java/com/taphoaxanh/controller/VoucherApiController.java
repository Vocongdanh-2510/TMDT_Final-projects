package com.taphoaxanh.controller;

import com.taphoaxanh.dto.VoucherApplyRequest;
import com.taphoaxanh.model.Customer;
import com.taphoaxanh.model.DeliveryMethod;
import com.taphoaxanh.model.Voucher;
import com.taphoaxanh.repository.CustomerRepository;
import com.taphoaxanh.service.CartService;
import com.taphoaxanh.service.VietQrService;
import com.taphoaxanh.service.VoucherService;
import com.taphoaxanh.util.AppUtils;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/voucher")
public class VoucherApiController {

    private final VoucherService voucherService;
    private final CartService cartService;
    private final VietQrService vietQrService;
    private final CustomerRepository customerRepository;

    public VoucherApiController(VoucherService voucherService,
                                CartService cartService,
                                VietQrService vietQrService,
                                CustomerRepository customerRepository) {
        this.voucherService = voucherService;
        this.cartService = cartService;
        this.vietQrService = vietQrService;
        this.customerRepository = customerRepository;
    }

    @PostMapping("/apply")
    public ResponseEntity<Map<String, Object>> applyVoucher(@Valid @RequestBody VoucherApplyRequest body,
                                                            HttpSession session) {
        long subtotal = cartService.getTotalAmount(session);
        DeliveryMethod deliveryMethod = body.getDeliveryMethod();
        long shippingFee = deliveryMethod.calculateFee(subtotal);
        String code = body.getCode() == null ? "" : body.getCode().trim();

        Customer customer = null;
        String customerName = "KHACH HANG";
        Object idObj = session.getAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY);
        if (idObj instanceof Long id) {
            customer = customerRepository.findById(id).orElse(null);
            if (customer != null && customer.getFullName() != null) {
                customerName = customer.getFullName();
            }
        }
        String transferContent = AppUtils.toAsciiUpper(customerName) + " THANH TOAN";

        long voucherDiscount = 0L;
        String appliedCode = "";
        boolean voucherOk = true;
        String message = "Đã cập nhật tổng thanh toán.";

        if (!code.isEmpty()) {
            try {
                String customerPhone = customer != null ? customer.getPhone() : null;
                Voucher voucher = voucherService.validateAndGet(code, subtotal, customerPhone);
                voucherDiscount = voucher.calculateDiscount(subtotal);
                appliedCode = voucher.getCode();
                message = "Áp dụng mã \"" + voucher.getCode() + "\" thành công!";
            } catch (IllegalArgumentException ex) {
                voucherOk = false;
                message = ex.getMessage();
            }
        }

        long afterVoucher = Math.max(0, subtotal - voucherDiscount);
        long availableXu = customer != null ? customer.getXuBalanceValue() : 0L;
        long requestedXu = Math.max(0L, body.getXuToUse());
        long xuDiscount = Math.min(Math.min(requestedXu, availableXu), afterVoucher);
        long finalAmount = Math.max(0, afterVoucher - xuDiscount) + shippingFee;

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", voucherOk);
        res.put("message", message);
        res.put("code", appliedCode);
        res.put("subtotal", subtotal);
        res.put("shippingFee", shippingFee);
        res.put("discountAmount", voucherDiscount);
        res.put("xuDiscount", xuDiscount);
        res.put("finalAmount", finalAmount);
        res.put("vietQrUrl", vietQrService.buildQrImageUrl(finalAmount, transferContent));

        return voucherOk ? ResponseEntity.ok(res) : ResponseEntity.badRequest().body(res);
    }
}
