package com.taphoaxanh.controller;

import com.taphoaxanh.config.ShipperAuthInterceptor;
import com.taphoaxanh.model.CustomerOrder;
import com.taphoaxanh.model.OrderStatus;
import com.taphoaxanh.model.PaymentMethod;
import com.taphoaxanh.model.PaymentStatus;
import com.taphoaxanh.model.Shipper;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.ShipperRepository;
import com.taphoaxanh.service.DeliveryEstimateService;
import com.taphoaxanh.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/shipper")
public class ShipperController {

    private final ShipperRepository shipperRepository;
    private final CustomerOrderRepository orderRepository;
    private final OrderService orderService;
    private final DeliveryEstimateService deliveryEstimateService;
    private final PasswordEncoder passwordEncoder;

    public ShipperController(ShipperRepository shipperRepository,
                             CustomerOrderRepository orderRepository,
                             OrderService orderService,
                             DeliveryEstimateService deliveryEstimateService,
                             PasswordEncoder passwordEncoder) {
        this.shipperRepository = shipperRepository;
        this.orderRepository = orderRepository;
        this.orderService = orderService;
        this.deliveryEstimateService = deliveryEstimateService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (session.getAttribute(ShipperAuthInterceptor.SHIPPER_SESSION_KEY) != null) {
            return "redirect:/shipper";
        }
        return "shipper/login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String username,
                          @RequestParam String password,
                          HttpServletRequest request,
                          Model model) {
        Shipper shipper = shipperRepository.findByUsernameIgnoreCase(username.trim()).orElse(null);
        if (shipper == null || !shipper.isActive() || !passwordEncoder.matches(password, shipper.getPasswordHash())) {
            model.addAttribute("error", "Tên đăng nhập hoặc mật khẩu Shipper không đúng (hoặc tài khoản đang bị khóa).");
            model.addAttribute("username", username);
            return "shipper/login";
        }
        request.getSession(true);
        request.changeSessionId();
        HttpSession session = request.getSession(false);
        session.setAttribute(ShipperAuthInterceptor.SHIPPER_SESSION_KEY, shipper.getId());
        session.setAttribute(ShipperAuthInterceptor.SHIPPER_NAME_SESSION_KEY, shipper.getFullName());
        return "redirect:/shipper";
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request, HttpSession session) {
        session.removeAttribute(ShipperAuthInterceptor.SHIPPER_SESSION_KEY);
        session.removeAttribute(ShipperAuthInterceptor.SHIPPER_NAME_SESSION_KEY);
        request.changeSessionId();
        return "redirect:/shipper/login";
    }

    @GetMapping({"", "/"})
    public String dashboard(HttpSession session, Model model) {
        Long shipperId = (Long) session.getAttribute(ShipperAuthInterceptor.SHIPPER_SESSION_KEY);
        Shipper shipper = shipperRepository.findById(shipperId).orElseThrow();
        List<CustomerOrder> orders = orderRepository.findByShipperIdOrderByCreatedAtDesc(shipperId);

        long pendingCount = orders.stream().filter(o -> o.getStatus() == OrderStatus.PENDING).count();
        long shippingCount = orders.stream().filter(o -> o.getStatus() == OrderStatus.SHIPPING).count();
        long completedCount = orders.stream().filter(o -> o.getStatus() == OrderStatus.COMPLETED).count();
        long codCollected = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED && o.getPaymentMethod() == PaymentMethod.COD)
                .mapToLong(CustomerOrder::getTotalAmount)
                .sum();

        Map<Long, String> mapsUrls = new LinkedHashMap<>();
        Map<Long, Long> codToCollect = new LinkedHashMap<>();
        for (CustomerOrder o : orders) {
            mapsUrls.put(o.getId(), deliveryEstimateService.buildGoogleMapsDirectionsUrl(o.getCustomerAddress()));
            long due = (o.getPaymentMethod() == PaymentMethod.COD && o.getPaymentStatusValue() != PaymentStatus.PAID)
                    ? o.getTotalAmount() : 0L;
            codToCollect.put(o.getId(), due);
        }

        model.addAttribute("shipper", shipper);
        model.addAttribute("orders", orders);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("shippingCount", shippingCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("codCollected", codCollected);
        model.addAttribute("mapsUrls", mapsUrls);
        model.addAttribute("codToCollect", codToCollect);
        model.addAttribute("storeOrigin", deliveryEstimateService.getStoreOriginAddress());
        return "shipper/dashboard";
    }

    @PostMapping("/orders/{id}/start")
    public String startDelivery(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Long shipperId = (Long) session.getAttribute(ShipperAuthInterceptor.SHIPPER_SESSION_KEY);
        try {
            orderService.shipperUpdateDelivery(id, shipperId, OrderStatus.SHIPPING, null);
            ra.addFlashAttribute("successMessage", "Đã nhận đơn và bắt đầu giao hàng!");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/shipper";
    }

    @PostMapping("/orders/{id}/complete")
    public String completeDelivery(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Long shipperId = (Long) session.getAttribute(ShipperAuthInterceptor.SHIPPER_SESSION_KEY);
        try {
            orderService.shipperUpdateDelivery(id, shipperId, OrderStatus.COMPLETED, null);
            ra.addFlashAttribute("successMessage", "Giao hàng thành công! Đã tự động cập nhật trạng thái thanh toán & thưởng 1% Xu cho khách.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/shipper";
    }

    @PostMapping("/orders/{id}/fail")
    public String failDelivery(@PathVariable Long id,
                               @RequestParam(required = false) String reason,
                               HttpSession session,
                               RedirectAttributes ra) {
        Long shipperId = (Long) session.getAttribute(ShipperAuthInterceptor.SHIPPER_SESSION_KEY);
        try {
            orderService.shipperUpdateDelivery(id, shipperId, OrderStatus.CANCELLED, reason);
            ra.addFlashAttribute("successMessage", "Đã ghi nhận giao thất bại và tự động hoàn kho / Voucher / Xu.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/shipper";
    }
}
