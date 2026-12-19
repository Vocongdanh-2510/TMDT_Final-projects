package com.taphoaxanh.controller;

import com.taphoaxanh.dto.VoucherApplyRequest;
import com.taphoaxanh.model.Customer;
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
        String code = body.getCode() == null ? "" : body.getCode().trim();
        Map<String, Object> res = new LinkedHashMap<>();

        String customerName = "KHACH HANG";
        Object idObj = session.getAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY);
        if (idObj instanceof Long id) {
            Customer c = customerRepository.findById(id).orElse(null);
            if (c != null && c.getFullName() != null) {
                customerName = c.getFullName();
            }
        }
        String transferContent = AppUtils.toAsciiUpper(customerName) + " THANH TOAN";

        if (code.isEmpty()) {
            res.put("success", true);
            res.put("message", "Đã bỏ mã giảm giá.");
            res.put("code", "");
            res.put("subtotal", subtotal);
            res.put("discountAmount", 0L);
            res.put("finalAmount", subtotal);
            res.put("vietQrUrl", vietQrService.buildQrImageUrl(subtotal, transferContent));
            return ResponseEntity.ok(res);
        }

        try {
            Voucher voucher = voucherService.validateAndGet(code, subtotal);
            long discount = voucher.calculateDiscount(subtotal);
            long finalAmount = Math.max(0, subtotal - discount);

            res.put("success", true);
            res.put("message", "Áp dụng mã \"" + voucher.getCode() + "\" thành công!");
            res.put("code", voucher.getCode());
            res.put("subtotal", subtotal);
            res.put("discountAmount", discount);
            res.put("finalAmount", finalAmount);
            res.put("vietQrUrl", vietQrService.buildQrImageUrl(finalAmount, transferContent));
            return ResponseEntity.ok(res);
        } catch (IllegalArgumentException ex) {
            res.put("success", false);
            res.put("message", ex.getMessage());
            res.put("subtotal", subtotal);
            res.put("discountAmount", 0L);
            res.put("finalAmount", subtotal);
            res.put("vietQrUrl", vietQrService.buildQrImageUrl(subtotal, transferContent));
            return ResponseEntity.badRequest().body(res);
        }
    }
}
