package com.taphoaxanh.controller;

import com.taphoaxanh.config.AdminAuthInterceptor;
import com.taphoaxanh.model.AdminUser;
import com.taphoaxanh.repository.AdminUserRepository;
import com.taphoaxanh.util.AppUtils;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminAuthController {

    private final AdminUserRepository adminUserRepository;

    public AdminAuthController(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (session.getAttribute(AdminAuthInterceptor.ADMIN_SESSION_KEY) != null) {
            return "redirect:/admin";
        }
        return "admin/login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String username,
                          @RequestParam String password,
                          HttpSession session,
                          Model model) {
        Optional<AdminUser> adminOpt = adminUserRepository.findByUsername(username.trim());
        if (adminOpt.isPresent() && adminOpt.get().getPasswordHash().equals(AppUtils.hashPassword(password))) {
            session.setAttribute(AdminAuthInterceptor.ADMIN_SESSION_KEY, adminOpt.get().getFullName());
            session.setAttribute("ADMIN_USERNAME", adminOpt.get().getUsername());
            return "redirect:/admin";
        }
        model.addAttribute("error", "Tên đăng nhập hoặc mật khẩu không đúng!");
        model.addAttribute("username", username);
        return "admin/login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute(AdminAuthInterceptor.ADMIN_SESSION_KEY);
        session.removeAttribute("ADMIN_USERNAME");
        return "redirect:/admin/login";
    }
}
