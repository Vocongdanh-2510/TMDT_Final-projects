package com.taphoaxanh.controller;

import com.taphoaxanh.model.Customer;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.CustomerRepository;
import com.taphoaxanh.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
public class CustomerAuthController {

    public static final String CUSTOMER_SESSION_KEY = "CUSTOMER_LOGGED_IN_ID";
    private static final String PENDING_OTP_PHONE = "PENDING_OTP_PHONE";
    private static final String PENDING_NEXT_URL = "PENDING_NEXT_URL";

    private final OtpService otpService;
    private final CustomerRepository customerRepository;
    private final CustomerOrderRepository orderRepository;

    public CustomerAuthController(OtpService otpService,
                                  CustomerRepository customerRepository,
                                  CustomerOrderRepository orderRepository) {
        this.otpService = otpService;
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false, defaultValue = "/") String next,
                            HttpSession session,
                            Model model) {
        if (session.getAttribute(CUSTOMER_SESSION_KEY) != null) {
            return "redirect:" + sanitizeNext(next);
        }
        String safeNext = sanitizeNext(next);
        session.setAttribute(PENDING_NEXT_URL, safeNext);
        model.addAttribute("next", safeNext);
        model.addAttribute("pendingPhone", session.getAttribute(PENDING_OTP_PHONE));
        return "store/login";
    }

    @PostMapping("/login/send-otp")
    public String sendOtp(@RequestParam String phone,
                          @RequestParam(required = false, defaultValue = "/") String next,
                          HttpServletRequest request,
                          HttpSession session,
                          RedirectAttributes ra) {
        String safeNext = sanitizeNext(next);
        session.setAttribute(PENDING_NEXT_URL, safeNext);
        try {
            String normalized = otpService.normalizePhone(phone);
            String otpCode = otpService.generateAndSendOtp(normalized, request.getRemoteAddr());
            session.setAttribute(PENDING_OTP_PHONE, normalized);
            ra.addFlashAttribute("otpSent", true);
            if (otpService.isDemoMode()) {
                ra.addFlashAttribute("demoOtpCode", otpCode);
            }
            ra.addFlashAttribute("successMessage",
                    "Mã xác thực OTP (6 chữ số) đã được gửi qua SMS tới số " + normalized);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/login?next=" + safeNext;
    }

    @PostMapping("/login/verify-otp")
    public String verifyOtp(@RequestParam String phone,
                            @RequestParam String otp,
                            @RequestParam(required = false, defaultValue = "/") String next,
                            HttpServletRequest request,
                            HttpSession session,
                            RedirectAttributes ra) {
        String safeNext = sanitizeNext(next);
        String normalized = otpService.normalizePhone(phone);
        if (!otpService.verifyOtp(normalized, otp)) {
            session.setAttribute(PENDING_OTP_PHONE, normalized);
            ra.addFlashAttribute("otpSent", true);
            ra.addFlashAttribute("errorMessage", "Mã OTP không chính xác hoặc đã hết hạn. Vui lòng thử lại hoặc gửi lại mã mới.");
            return "redirect:/login?next=" + safeNext;
        }

        Customer customer = customerRepository.findByPhone(normalized)
                .orElseGet(() -> customerRepository.save(new Customer(normalized, "", "")));

        // Rotate session ID to prevent session fixation
        request.changeSessionId();
        HttpSession activeSession = request.getSession(false);
        activeSession.removeAttribute(PENDING_OTP_PHONE);
        activeSession.setAttribute(CUSTOMER_SESSION_KEY, customer.getId());

        if (!customer.isProfileComplete()) {
            ra.addFlashAttribute("infoMessage",
                    "Xác thực OTP thành công! Vui lòng nhập Họ tên & Địa chỉ giao hàng 1 lần duy nhất để sử dụng cho mọi đơn hàng.");
            return "redirect:/account?setup=true&next=" + safeNext;
        }

        ra.addFlashAttribute("successMessage", "Xin chào " + customer.getFullName() + "! Bạn đã đăng nhập thành công.");
        return "redirect:" + safeNext;
    }

    @GetMapping("/account")
    public String accountPage(@RequestParam(required = false, defaultValue = "false") boolean setup,
                              @RequestParam(required = false) String next,
                              HttpSession session,
                              Model model) {
        Customer customer = getLoggedInCustomer(session);
        if (customer == null) {
            return "redirect:/login?next=/account";
        }
        model.addAttribute("customer", customer);
        model.addAttribute("setup", setup);
        model.addAttribute("next", next != null ? sanitizeNext(next) : "");
        model.addAttribute("myOrders", orderRepository.findByCustomerPhoneOrderByCreatedAtDesc(customer.getPhone()));
        return "store/account";
    }

    @PostMapping("/account/profile")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam String address,
                                @RequestParam(required = false) String next,
                                HttpSession session,
                                RedirectAttributes ra) {
        Customer customer = getLoggedInCustomer(session);
        if (customer == null) {
            return "redirect:/login";
        }
        if (fullName == null || fullName.isBlank() || address == null || address.isBlank()) {
            ra.addFlashAttribute("errorMessage", "Vui lòng nhập đầy đủ Họ và tên cùng Địa chỉ giao hàng.");
            return "redirect:/account" + (next != null && !next.isBlank() ? "?setup=true&next=" + sanitizeNext(next) : "");
        }
        customer.setFullName(fullName.trim());
        customer.setAddress(address.trim());
        customer.setUpdatedAt(LocalDateTime.now());
        customerRepository.save(customer);

        ra.addFlashAttribute("successMessage", "Đã lưu thông tin khách hàng thành công!");
        if (next != null && !next.isBlank() && !"/".equals(next)) {
            return "redirect:" + sanitizeNext(next);
        }
        return "redirect:/account";
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request, HttpSession session, RedirectAttributes ra) {
        session.removeAttribute(CUSTOMER_SESSION_KEY);
        session.removeAttribute(PENDING_OTP_PHONE);
        session.removeAttribute(StoreController.RECENT_ORDERS_SESSION_KEY);
        request.changeSessionId();
        ra.addFlashAttribute("successMessage", "Bạn đã đăng xuất tài khoản.");
        return "redirect:/";
    }

    private Customer getLoggedInCustomer(HttpSession session) {
        Object idObj = session.getAttribute(CUSTOMER_SESSION_KEY);
        if (idObj instanceof Long id) {
            return customerRepository.findById(id).orElse(null);
        }
        return null;
    }

    private String sanitizeNext(String next) {
        if (next == null || next.isBlank() || !next.startsWith("/") || next.startsWith("//")) {
            return "/";
        }
        return next;
    }
}
