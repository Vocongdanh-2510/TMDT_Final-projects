package com.taphoaxanh.service;

import com.taphoaxanh.model.Voucher;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.VoucherRepository;
import com.taphoaxanh.util.AppUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VoucherService {

    private final VoucherRepository voucherRepository;
    private final CustomerOrderRepository orderRepository;

    public VoucherService(VoucherRepository voucherRepository,
                          CustomerOrderRepository orderRepository) {
        this.voucherRepository = voucherRepository;
        this.orderRepository = orderRepository;
    }

    public List<Voucher> findAll() {
        return voucherRepository.findAllByOrderByIdDesc();
    }

    public List<Voucher> findActiveVouchers() {
        return voucherRepository.findByActiveTrueOrderByIdDesc().stream()
                .filter(v -> !v.isNotStarted() && !v.isExpired() && !v.isExhausted())
                .toList();
    }

    public Voucher validateAndGet(String rawCode, long orderSubtotal) {
        return validateAndGet(rawCode, orderSubtotal, null);
    }

    public Voucher validateAndGet(String rawCode, long orderSubtotal, String customerPhone) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập mã giảm giá.");
        }
        String code = rawCode.trim().toUpperCase();
        Voucher voucher = voucherRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new IllegalArgumentException("Mã giảm giá \"" + code + "\" không tồn tại."));

        if (!voucher.isActive()) {
            throw new IllegalArgumentException("Mã giảm giá \"" + code + "\" hiện đang tạm khóa.");
        }
        if (voucher.isNotStarted()) {
            throw new IllegalArgumentException("Mã giảm giá \"" + code + "\" chưa đến thời gian áp dụng.");
        }
        if (voucher.isExpired()) {
            throw new IllegalArgumentException("Mã giảm giá \"" + code + "\" đã hết hạn sử dụng.");
        }
        if (voucher.isExhausted()) {
            throw new IllegalArgumentException("Mã giảm giá \"" + code + "\" đã hết lượt sử dụng.");
        }
        if (orderSubtotal < voucher.getMinOrderAmount()) {
            throw new IllegalArgumentException("Mã \"" + code + "\" chỉ áp dụng cho đơn từ "
                    + String.format("%,d", voucher.getMinOrderAmount()).replace(',', '.') + "₫ trở lên.");
        }
        if (customerPhone != null && !customerPhone.isBlank()) {
            String normPhone = AppUtils.normalizePhone(customerPhone);
            long usedByCustomer = orderRepository.countActiveOrdersByPhoneAndVoucher(normPhone, voucher.getCode());
            if (usedByCustomer >= voucher.getMaxUsagePerCustomerValue()) {
                throw new IllegalArgumentException("Bạn đã dùng hết lượt cho phép của mã giảm giá \"" + code + "\".");
            }
        }
        return voucher;
    }

    @Transactional
    public void markUsed(Voucher voucher) {
        if (voucher != null) {
            int updated = voucherRepository.incrementUsedCountIfAvailable(voucher.getId());
            if (updated == 0) {
                throw new IllegalStateException("Mã giảm giá \"" + voucher.getCode() + "\" vừa hết lượt sử dụng.");
            }
        }
    }

    @Transactional
    public void releaseUsage(String voucherCode) {
        if (voucherCode != null && !voucherCode.isBlank()) {
            voucherRepository.decrementUsedCountByCode(voucherCode.trim());
        }
    }

    @Transactional
    public Voucher save(Voucher form) {
        if (form.getCode() == null || form.getCode().isBlank()) {
            throw new IllegalArgumentException("Mã giảm giá không được để trống.");
        }
        String cleanCode = form.getCode().trim().toUpperCase().replaceAll("\\s+", "");
        if (form.getDiscountType() == Voucher.DiscountType.PERCENT) {
            if (form.getDiscountValue() < 1 || form.getDiscountValue() > 100) {
                throw new IllegalArgumentException("Mức giảm theo phần trăm phải nằm trong khoảng 1% đến 100%.");
            }
        } else {
            if (form.getDiscountValue() < 1000) {
                throw new IllegalArgumentException("Mức giảm tiền trực tiếp tối thiểu là 1.000₫.");
            }
        }
        if (form.getStartDate() != null && form.getExpiryDate() != null
                && form.getExpiryDate().isBefore(form.getStartDate())) {
            throw new IllegalArgumentException("Ngày hết hạn không được nhỏ hơn ngày bắt đầu.");
        }

        Voucher existingWithCode = voucherRepository.findByCodeIgnoreCase(cleanCode).orElse(null);
        if (existingWithCode != null && (form.getId() == null || !existingWithCode.getId().equals(form.getId()))) {
            throw new IllegalArgumentException("Mã giảm giá \"" + cleanCode + "\" đã tồn tại.");
        }

        Voucher target = (form.getId() != null)
                ? voucherRepository.findById(form.getId()).orElseGet(Voucher::new)
                : new Voucher();
        target.setCode(cleanCode);
        target.setDescription(form.getDescription() != null ? form.getDescription().trim() : "");
        target.setDiscountType(form.getDiscountType());
        target.setDiscountValue(form.getDiscountValue());
        target.setMinOrderAmount(Math.max(0, form.getMinOrderAmount()));
        target.setMaxDiscountAmount(form.getMaxDiscountAmount() != null && form.getMaxDiscountAmount() > 0
                ? form.getMaxDiscountAmount() : null);
        target.setUsageLimit(Math.max(1, form.getUsageLimit()));
        target.setMaxUsagePerCustomer(form.getMaxUsagePerCustomer() != null && form.getMaxUsagePerCustomer() > 0
                ? form.getMaxUsagePerCustomer() : 1);
        target.setStartDate(form.getStartDate());
        target.setExpiryDate(form.getExpiryDate());
        target.setActive(form.isActive());
        return voucherRepository.save(target);
    }

    @Transactional
    public void toggleActive(Long id) {
        voucherRepository.findById(id).ifPresent(v -> {
            v.setActive(!v.isActive());
            voucherRepository.save(v);
        });
    }

    @Transactional
    public void delete(Long id) {
        voucherRepository.deleteById(id);
    }
}
