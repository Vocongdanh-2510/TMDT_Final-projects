package com.taphoaxanh.controller;

import com.taphoaxanh.dto.CustomerSummary;
import com.taphoaxanh.model.CustomerOrder;
import com.taphoaxanh.model.OrderStatus;
import com.taphoaxanh.model.PaymentStatus;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.ShipperRepository;
import com.taphoaxanh.service.DeliveryEstimateService;
import com.taphoaxanh.service.OrderService;
import com.taphoaxanh.service.VietQrService;
import com.taphoaxanh.util.AppUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminOrderController {

    private final OrderService orderService;
    private final CustomerOrderRepository orderRepository;
    private final ShipperRepository shipperRepository;
    private final DeliveryEstimateService deliveryEstimateService;
    private final VietQrService vietQrService;

    public AdminOrderController(OrderService orderService,
                                CustomerOrderRepository orderRepository,
                                ShipperRepository shipperRepository,
                                DeliveryEstimateService deliveryEstimateService,
                                VietQrService vietQrService) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.shipperRepository = shipperRepository;
        this.deliveryEstimateService = deliveryEstimateService;
        this.vietQrService = vietQrService;
    }

    @GetMapping("/orders")
    public String listOrders(@RequestParam(required = false) OrderStatus status,
                             @RequestParam(required = false) String phone,
                             Model model) {
        List<CustomerOrder> orders;
        if (phone != null && !phone.isBlank()) {
            orders = orderRepository.findByCustomerPhoneOrderByCreatedAtDesc(AppUtils.normalizePhone(phone));
        } else {
            orders = orderService.findAllOrders(status);
        }
        model.addAttribute("activePage", "orders");
        model.addAttribute("orders", orders);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("phoneFilter", phone != null ? phone : "");
        model.addAttribute("allStatuses", OrderStatus.values());
        return "admin/orders";
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        CustomerOrder order = orderService.findById(id).orElse(null);
        if (order == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng.");
            return "redirect:/admin/orders";
        }
        model.addAttribute("activePage", "orders");
        model.addAttribute("order", order);
        model.addAttribute("allStatuses", OrderStatus.values());
        model.addAttribute("paymentStatuses", PaymentStatus.values());
        model.addAttribute("activeShippers", shipperRepository.findByActiveTrueOrderByFullNameAsc());
        model.addAttribute("googleMapsUrl", deliveryEstimateService.buildGoogleMapsDirectionsUrl(order.getCustomerAddress()));
        model.addAttribute("carriers", List.of(
                "Shipper nội bộ Tạp Hóa Xanh (Hỏa tốc 2h)",
                "GHN - Giao Hàng Nhanh",
                "GHTK - Giao Hàng Tiết Kiệm",
                "J&T Express",
                "Viettel Post"
        ));
        return "admin/order-detail";
    }

    @PostMapping("/orders/{id}/status")
    public String updateOrderStatus(@PathVariable Long id,
                                    @RequestParam OrderStatus status,
                                    @RequestParam(required = false) String shippingCarrier,
                                    @RequestParam(required = false, defaultValue = "detail") String returnTo,
                                    RedirectAttributes ra) {
        try {
            orderService.updateStatus(id, status, shippingCarrier);
            ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái đơn hàng sang: " + status.getLabel());
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        if ("list".equals(returnTo)) {
            return "redirect:/admin/orders";
        }
        return "redirect:/admin/orders/" + id;
    }

    @PostMapping("/orders/{id}/assign-shipper")
    public String assignShipper(@PathVariable Long id,
                                @RequestParam(required = false) Long shipperId,
                                RedirectAttributes ra) {
        try {
            orderService.assignShipper(id, shipperId);
            ra.addFlashAttribute("successMessage", shipperId != null
                    ? "Đã phân công Shipper nội bộ giao đơn hàng thành công!"
                    : "Đã hủy phân công Shipper nội bộ.");
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/orders/" + id;
    }

    @PostMapping("/orders/{id}/payment-status")
    public String updatePaymentStatus(@PathVariable Long id,
                                      @RequestParam PaymentStatus paymentStatus,
                                      @RequestParam(required = false) String paymentReference,
                                      RedirectAttributes ra) {
        try {
            orderService.updatePaymentStatus(id, paymentStatus, paymentReference);
            ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái thanh toán: " + paymentStatus.getLabel());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/orders/" + id;
    }

    @GetMapping("/orders/{id}/invoice")
    public String printInvoice(@PathVariable Long id, Model model, RedirectAttributes ra) {
        CustomerOrder order = orderService.findById(id).orElse(null);
        if (order == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng.");
            return "redirect:/admin/orders";
        }
        String transferContent = AppUtils.toAsciiUpper(order.getCustomerName()) + " " + order.getOrderCode();
        model.addAttribute("order", order);
        model.addAttribute("bankConfig", vietQrService.getActiveConfig());
        model.addAttribute("transferContent", transferContent);
        model.addAttribute("vietQrUrl", vietQrService.buildQrImageUrl(order.getTotalAmount(), transferContent));
        return "admin/invoice";
    }

    @GetMapping("/orders/export")
    public ResponseEntity<byte[]> exportOrdersCsv() {
        List<CustomerOrder> orders = orderRepository.findAllByOrderByCreatedAtDesc();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("Ma Don,Ngay Dat,Khach Hang,So Dien Thoai,Dia Chi,Thanh Toan,Ma Giam Gia,Giam Gia (VND),Tong Thanh Toan (VND),Trang Thai\n");
        for (CustomerOrder o : orders) {
            sb.append(csvEscape(o.getOrderCode())).append(',')
                    .append(csvEscape(o.getCreatedAt().format(fmt))).append(',')
                    .append(csvEscape(o.getCustomerName())).append(',')
                    .append(csvEscape(o.getCustomerPhone())).append(',')
                    .append(csvEscape(o.getCustomerAddress())).append(',')
                    .append(csvEscape(o.getPaymentMethod().getLabel())).append(',')
                    .append(csvEscape(o.getVoucherCode() != null ? o.getVoucherCode() : "")).append(',')
                    .append(o.getDiscountAmountValue()).append(',')
                    .append(o.getTotalAmount()).append(',')
                    .append(csvEscape(o.getStatus().getLabel())).append('\n');
        }
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"don-hang-taphoaxanh.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }

    @GetMapping("/customers")
    public String listCustomers(@RequestParam(required = false) String keyword, Model model) {
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        // DB-side GROUP BY aggregation (avoids loading all orders into RAM)
        List<CustomerSummary> customers = orderRepository.findCustomerSummaries(cleanKeyword);
        model.addAttribute("activePage", "customers");
        model.addAttribute("customers", customers);
        model.addAttribute("keyword", cleanKeyword);
        return "admin/customers";
    }

    private String csvEscape(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
