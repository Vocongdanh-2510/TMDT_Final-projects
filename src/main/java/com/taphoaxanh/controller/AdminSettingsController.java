package com.taphoaxanh.controller;

import com.taphoaxanh.model.AdminUser;
import com.taphoaxanh.model.BankConfig;
import com.taphoaxanh.repository.AdminUserRepository;
import com.taphoaxanh.service.VietQrService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminSettingsController {

    private final AdminUserRepository adminUserRepository;
    private final VietQrService vietQrService;
    private final PasswordEncoder passwordEncoder;

    public AdminSettingsController(AdminUserRepository adminUserRepository,
                                   VietQrService vietQrService,
                                   PasswordEncoder passwordEncoder) {
        this.adminUserRepository = adminUserRepository;
        this.vietQrService = vietQrService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/account")
    public String accountPage(HttpSession session, Model model) {
        String username = (String) session.getAttribute("ADMIN_USERNAME");
        if (username == null) {
            username = "admin";
        }
        AdminUser admin = adminUserRepository.findByUsername(username).orElse(null);
        model.addAttribute("activePage", "account");
        model.addAttribute("adminUser", admin);
        return "admin/account";
    }

    @PostMapping("/account/password")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 HttpSession session,
                                 RedirectAttributes ra) {
        String username = (String) session.getAttribute("ADMIN_USERNAME");
        if (username == null) {
            username = "admin";
        }
        AdminUser admin = adminUserRepository.findByUsername(username).orElse(null);
        if (admin == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy tài khoản quản trị.");
            return "redirect:/admin/account";
        }
        if (!passwordEncoder.matches(currentPassword, admin.getPasswordHash())) {
            ra.addFlashAttribute("errorMessage", "Mật khẩu hiện tại không chính xác!");
            return "redirect:/admin/account";
        }
        if (newPassword == null || newPassword.length() < 6) {
            ra.addFlashAttribute("errorMessage", "Mật khẩu mới phải có ít nhất 6 ký tự.");
            return "redirect:/admin/account";
        }
        if (!newPassword.equals(confirmPassword)) {
            ra.addFlashAttribute("errorMessage", "Xác nhận mật khẩu mới không khớp.");
            return "redirect:/admin/account";
        }

        admin.setPasswordHash(passwordEncoder.encode(newPassword));
        adminUserRepository.save(admin);
        ra.addFlashAttribute("successMessage", "Đổi mật khẩu quản trị thành công!");
        return "redirect:/admin/account";
    }

    @GetMapping("/bank-config")
    public String bankConfigPage(Model model) {
        BankConfig cfg = vietQrService.getActiveConfig();
        model.addAttribute("activePage", "bank-config");
        model.addAttribute("bankConfig", cfg);
        model.addAttribute("supportedBanks", vietQrService.getSupportedBanks());
        model.addAttribute("previewQrUrl", vietQrService.buildQrImageUrl(cfg, 50000, "THANHTOAN THX-DEMO-1001"));
        return "admin/bank-config";
    }

    @PostMapping("/bank-config")
    public String saveBankConfig(@RequestParam String bankCode,
                                 @RequestParam String accountNumber,
                                 @RequestParam String accountName,
                                 @RequestParam(defaultValue = "compact2") String qrTemplate,
                                 RedirectAttributes ra) {
        if (accountNumber == null || accountNumber.isBlank() || accountName == null || accountName.isBlank()) {
            ra.addFlashAttribute("errorMessage", "Vui lòng nhập đầy đủ số tài khoản và tên chủ tài khoản.");
            return "redirect:/admin/bank-config";
        }
        vietQrService.saveConfig(bankCode, accountNumber, accountName, qrTemplate);
        ra.addFlashAttribute("successMessage", "Đã lưu cấu hình ngân hàng & tự động cập nhật mã VietQR!");
        return "redirect:/admin/bank-config";
    }
}
