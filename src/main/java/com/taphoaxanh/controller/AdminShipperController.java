package com.taphoaxanh.controller;

import com.taphoaxanh.model.OrderStatus;
import com.taphoaxanh.model.Shipper;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.ShipperRepository;
import com.taphoaxanh.util.AppUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/shippers")
public class AdminShipperController {

    private final ShipperRepository shipperRepository;
    private final CustomerOrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminShipperController(ShipperRepository shipperRepository,
                                  CustomerOrderRepository orderRepository,
                                  PasswordEncoder passwordEncoder) {
        this.shipperRepository = shipperRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String listShippers(Model model) {
        List<Shipper> shippers = shipperRepository.findAllByOrderByIdDesc();
        Map<Long, Long> shippingMap = new LinkedHashMap<>();
        Map<Long, Long> completedMap = new LinkedHashMap<>();
        for (Shipper s : shippers) {
            shippingMap.put(s.getId(), orderRepository.countByShipperIdAndStatus(s.getId(), OrderStatus.SHIPPING));
            completedMap.put(s.getId(), orderRepository.countByShipperIdAndStatus(s.getId(), OrderStatus.COMPLETED));
        }
        model.addAttribute("activePage", "shippers");
        model.addAttribute("shippers", shippers);
        model.addAttribute("shippingMap", shippingMap);
        model.addAttribute("completedMap", completedMap);
        return "admin/shippers";
    }

    @PostMapping("/save")
    public String createShipper(@RequestParam String username,
                                @RequestParam String password,
                                @RequestParam String fullName,
                                @RequestParam String phone,
                                @RequestParam(required = false) String vehiclePlate,
                                RedirectAttributes ra) {
        String cleanUser = username == null ? "" : username.trim().toLowerCase();
        String normPhone = AppUtils.normalizePhone(phone);
        if (cleanUser.length() < 4 || password == null || password.length() < 6) {
            ra.addFlashAttribute("errorMessage", "Tên đăng nhập tối thiểu 4 ký tự và mật khẩu tối thiểu 6 ký tự.");
            return "redirect:/admin/shippers";
        }
        if (!AppUtils.isValidVietnamPhone(normPhone)) {
            ra.addFlashAttribute("errorMessage", "Số điện thoại Shipper không hợp lệ.");
            return "redirect:/admin/shippers";
        }
        if (shipperRepository.findByUsernameIgnoreCase(cleanUser).isPresent()) {
            ra.addFlashAttribute("errorMessage", "Tên đăng nhập \"" + cleanUser + "\" đã tồn tại.");
            return "redirect:/admin/shippers";
        }
        Shipper s = new Shipper(
                cleanUser,
                passwordEncoder.encode(password),
                fullName.trim(),
                normPhone,
                vehiclePlate != null ? vehiclePlate.trim() : ""
        );
        shipperRepository.save(s);
        ra.addFlashAttribute("successMessage", "Đã thêm nhân viên giao hàng \"" + s.getFullName() + "\" thành công!");
        return "redirect:/admin/shippers";
    }

    @PostMapping("/{id}/toggle")
    public String toggleActive(@PathVariable Long id, RedirectAttributes ra) {
        shipperRepository.findById(id).ifPresent(s -> {
            s.setActive(!s.isActive());
            shipperRepository.save(s);
        });
        ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái nhân viên giao hàng.");
        return "redirect:/admin/shippers";
    }
}
