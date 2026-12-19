package com.taphoaxanh.controller;

import com.taphoaxanh.model.Voucher;
import com.taphoaxanh.service.VoucherService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/admin/vouchers")
public class AdminVoucherController {

    private final VoucherService voucherService;

    public AdminVoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping
    public String listVouchers(Model model) {
        Voucher newVoucher = new Voucher();
        newVoucher.setActive(true);
        newVoucher.setUsageLimit(100);
        newVoucher.setExpiryDate(LocalDate.now().plusMonths(3));
        model.addAttribute("activePage", "vouchers");
        model.addAttribute("vouchers", voucherService.findAll());
        model.addAttribute("voucherForm", newVoucher);
        model.addAttribute("discountTypes", Voucher.DiscountType.values());
        return "admin/vouchers";
    }

    @PostMapping("/save")
    public String saveVoucher(@ModelAttribute Voucher voucher, RedirectAttributes ra) {
        try {
            voucherService.save(voucher);
            ra.addFlashAttribute("successMessage",
                    "Đã lưu mã giảm giá \"" + voucher.getCode().toUpperCase() + "\" thành công!");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Lỗi lưu mã giảm giá (có thể mã đã tồn tại): " + ex.getMessage());
        }
        return "redirect:/admin/vouchers";
    }

    @PostMapping("/{id}/toggle")
    public String toggleVoucher(@PathVariable Long id, RedirectAttributes ra) {
        voucherService.toggleActive(id);
        ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái mã giảm giá.");
        return "redirect:/admin/vouchers";
    }

    @PostMapping("/{id}/delete")
    public String deleteVoucher(@PathVariable Long id, RedirectAttributes ra) {
        voucherService.delete(id);
        ra.addFlashAttribute("successMessage", "Đã xóa mã giảm giá.");
        return "redirect:/admin/vouchers";
    }
}
