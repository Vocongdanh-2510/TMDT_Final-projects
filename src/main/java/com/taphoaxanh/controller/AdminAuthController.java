package com.taphoaxanh.controller;

import com.taphoaxanh.config.AdminAuthInterceptor;
import com.taphoaxanh.model.AdminUser;
import com.taphoaxanh.repository.AdminUserRepository;
import com.taphoaxanh.service.RateLimiterService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private final PasswordEncoder passwordEncoder;
    private final RateLimiterService rateLimiterService;

    public AdminAuthController(AdminUserRepository adminUserRepository,
                               PasswordEncoder passwordEncoder,
                               RateLimiterService rateLimiterService) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.rateLimiterService = rateLimiterService;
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
                          HttpServletRequest request,
                          HttpSession session,
                          Model model) {
        String ipKey = "admin-login:" + request.getRemoteAddr();
        if (!rateLimiterService.allowRequest(ipKey, 10, 300)) {
            model.addAttribute("error", "Quá nhiều lần thử đăng nhập. Vui lòng thử lại sau 5 phút.");
            model.addAttribute("username", username);
            return "admin/login";
        }

        Optional<AdminUser> adminOpt = adminUserRepository.findByUsername(username.trim());
        if (adminOpt.isPresent() && passwordEncoder.matches(password, adminOpt.get().getPasswordHash())) {
            rateLimiterService.reset(ipKey);
            // Rotate session ID to prevent session fixation
            request.changeSessionId();
            HttpSession activeSession = request.getSession(false);
            activeSession.setAttribute(AdminAuthInterceptor.ADMIN_SESSION_KEY, adminOpt.get().getFullName());
            activeSession.setAttribute("ADMIN_USERNAME", adminOpt.get().getUsername());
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
