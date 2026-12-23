package com.taphoaxanh.service;

import com.taphoaxanh.model.Voucher;
import com.taphoaxanh.repository.VoucherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VoucherService {

    private final VoucherRepository voucherRepository;

    public VoucherService(VoucherRepository voucherRepository) {
        this.voucherRepository = voucherRepository;
    }

    public List<Voucher> findAll() {
        return voucherRepository.findAllByOrderByIdDesc();
    }

    public List<Voucher> findActiveVouchers() {
        return voucherRepository.findByActiveTrueOrderByIdDesc().stream()
                .filter(v -> !v.isExpired() && !v.isExhausted())
                .toList();
    }

    public Voucher validateAndGet(String rawCode, long orderSubtotal) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập mã giảm giá.");
        }
        String code = rawCode.trim().toUpperCase();
        Voucher voucher = voucherRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new IllegalArgumentException("Mã giảm giá \"" + code + "\" không tồn tại."));

        if (!voucher.isActive()) {
            throw new IllegalArgumentException("Mã giảm giá \"" + code + "\" hiện đang tạm khóa.");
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
        Voucher target = (form.getId() != null)
                ? voucherRepository.findById(form.getId()).orElseGet(Voucher::new)
                : new Voucher();
        target.setCode(form.getCode().trim().toUpperCase().replaceAll("\\s+", ""));
        target.setDescription(form.getDescription() != null ? form.getDescription().trim() : "");
        target.setDiscountType(form.getDiscountType());
        target.setDiscountValue(Math.max(1, form.getDiscountValue()));
        target.setMinOrderAmount(Math.max(0, form.getMinOrderAmount()));
        target.setMaxDiscountAmount(form.getMaxDiscountAmount() != null && form.getMaxDiscountAmount() > 0
                ? form.getMaxDiscountAmount() : null);
        target.setUsageLimit(Math.max(1, form.getUsageLimit()));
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
