package com.taphoaxanh.controller;

import com.taphoaxanh.dto.CustomerSummary;
import com.taphoaxanh.model.*;
import com.taphoaxanh.repository.AdminUserRepository;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.ProductRepository;
import com.taphoaxanh.service.CatalogService;
import com.taphoaxanh.service.OrderService;
import com.taphoaxanh.service.VietQrService;
import com.taphoaxanh.service.VoucherService;
import com.taphoaxanh.util.AppUtils;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final int LOW_STOCK_THRESHOLD = 10;

    private final CatalogService catalogService;
    private final OrderService orderService;
    private final ProductRepository productRepository;
    private final CustomerOrderRepository orderRepository;
    private final AdminUserRepository adminUserRepository;
    private final VietQrService vietQrService;
    private final VoucherService voucherService;

    public AdminController(CatalogService catalogService,
                           OrderService orderService,
                           ProductRepository productRepository,
                           CustomerOrderRepository orderRepository,
                           AdminUserRepository adminUserRepository,
                           VietQrService vietQrService,
                           VoucherService voucherService) {
        this.catalogService = catalogService;
        this.orderService = orderService;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.adminUserRepository = adminUserRepository;
        this.vietQrService = vietQrService;
        this.voucherService = voucherService;
    }

    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        long completedRevenue = orderRepository.sumTotalAmountByStatus(OrderStatus.COMPLETED);
        long activeRevenue = orderRepository.sumTotalActiveRevenue();
        long pendingOrders = orderRepository.countByStatus(OrderStatus.PENDING);
        long shippingOrders = orderRepository.countByStatus(OrderStatus.SHIPPING);
        long completedOrders = orderRepository.countByStatus(OrderStatus.COMPLETED);
        long cancelledOrders = orderRepository.countByStatus(OrderStatus.CANCELLED);
        long totalOrders = orderRepository.count();
        long totalProducts = productRepository.count();
        long lowStockCount = productRepository.countByActiveTrueAndStockLessThanEqual(LOW_STOCK_THRESHOLD);

        List<Product> lowStockProducts = catalogService.findLowStockProducts(LOW_STOCK_THRESHOLD);
        List<CustomerOrder> allOrders = orderRepository.findAllByOrderByCreatedAtDesc();
        List<CustomerOrder> recentOrders = allOrders.stream().limit(6).toList();

        // 7-day revenue chart data
        LocalDate today = LocalDate.now();
        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("dd/MM");
        List<String> chartLabels = new ArrayList<>();
        List<Long> chartRevenue = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            chartLabels.add(day.format(labelFmt));
            long dayTotal = allOrders.stream()
                    .filter(o -> o.getStatus() != OrderStatus.CANCELLED
                            && o.getCreatedAt().toLocalDate().equals(day))
                    .mapToLong(CustomerOrder::getTotalAmount)
                    .sum();
            chartRevenue.add(dayTotal);
        }

        model.addAttribute("activePage", "dashboard");
        model.addAttribute("completedRevenue", completedRevenue);
        model.addAttribute("activeRevenue", activeRevenue);
        model.addAttribute("pendingOrders", pendingOrders);
        model.addAttribute("shippingOrders", shippingOrders);
        model.addAttribute("completedOrders", completedOrders);
        model.addAttribute("cancelledOrders", cancelledOrders);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalProducts", totalProducts);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("lowStockProducts", lowStockProducts);
        model.addAttribute("recentOrders", recentOrders);
        model.addAttribute("chartLabels", chartLabels);
        model.addAttribute("chartRevenue", chartRevenue);
        return "admin/dashboard";
    }

    // ==================== PRODUCTS CRUD + QUICK STOCK + UPLOAD ====================

    @GetMapping("/products")
    public String listProducts(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) Long categoryId,
                               Model model) {
        model.addAttribute("activePage", "products");
        model.addAttribute("products", catalogService.searchAdminProducts(keyword, categoryId));
        model.addAttribute("categories", catalogService.findAllCategories());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("selectedCategoryId", categoryId);
        return "admin/products";
    }

    @GetMapping("/products/new")
    public String newProductForm(Model model) {
        Product product = new Product();
        product.setActive(true);
        product.setStock(20);
        product.setUnit("gói");
        model.addAttribute("activePage", "products");
        model.addAttribute("product", product);
        model.addAttribute("categories", catalogService.findAllCategories());
        model.addAttribute("isEdit", false);
        return "admin/product-form";
    }

    @GetMapping("/products/{id}/edit")
    public String editProductForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Product product = catalogService.findProductById(id).orElse(null);
        if (product == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm.");
            return "redirect:/admin/products";
        }
        model.addAttribute("activePage", "products");
        model.addAttribute("product", product);
        model.addAttribute("categories", catalogService.findAllCategories());
        model.addAttribute("isEdit", true);
        return "admin/product-form";
    }

    @PostMapping("/products/save")
    public String saveProduct(@ModelAttribute Product product,
                              @RequestParam Long categoryId,
                              @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                              RedirectAttributes ra) {
        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                String uploadedUrl = storeUploadedImage(imageFile);
                product.setImageUrl(uploadedUrl);
            }
            catalogService.saveProduct(product, categoryId);
            ra.addFlashAttribute("successMessage",
                    product.getId() == null ? "Đã thêm sản phẩm mới thành công!" : "Đã cập nhật sản phẩm thành công!");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Lỗi: " + ex.getMessage());
        }
        return "redirect:/admin/products";
    }

    @PostMapping("/products/{id}/stock")
    public String quickUpdateStock(@PathVariable Long id,
                                   @RequestParam int stock,
                                   RedirectAttributes ra) {
        productRepository.findById(id).ifPresentOrElse(p -> {
            p.setStock(Math.max(0, stock));
            productRepository.save(p);
            ra.addFlashAttribute("successMessage",
                    "Đã cập nhật tồn kho \"" + p.getName() + "\" thành " + p.getStock() + " " + p.getUnit());
        }, () -> ra.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm."));
        return "redirect:/admin/products";
    }

    @PostMapping("/products/{id}/toggle-active")
    public String toggleProductActive(@PathVariable Long id, RedirectAttributes ra) {
        productRepository.findById(id).ifPresentOrElse(p -> {
            p.setActive(!p.isActive());
            productRepository.save(p);
            ra.addFlashAttribute("successMessage",
                    "Đã chuyển \"" + p.getName() + "\" sang trạng thái: " + (p.isActive() ? "Đang bán" : "Đang ẩn"));
        }, () -> ra.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm."));
        return "redirect:/admin/products";
    }

    @PostMapping("/products/{id}/delete")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes ra) {
        catalogService.deleteProduct(id);
        ra.addFlashAttribute("successMessage", "Đã xóa (hoặc ẩn) sản phẩm thành công.");
        return "redirect:/admin/products";
    }

    // ==================== CATEGORIES CRUD ====================

    @GetMapping("/categories")
    public String listCategories(@RequestParam(required = false) Long editId, Model model) {
        model.addAttribute("activePage", "categories");
        model.addAttribute("categories", catalogService.findAllCategories());
        Category formCategory = editId != null
                ? catalogService.findCategoryById(editId).orElse(new Category())
                : new Category();
        model.addAttribute("categoryForm", formCategory);
        return "admin/categories";
    }

    @PostMapping("/categories/save")
    public String saveCategory(@ModelAttribute Category category, RedirectAttributes ra) {
        try {
            catalogService.saveCategory(category);
            ra.addFlashAttribute("successMessage",
                    category.getId() == null ? "Đã thêm danh mục mới!" : "Đã cập nhật danh mục!");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Lỗi: " + ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes ra) {
        try {
            catalogService.deleteCategory(id);
            ra.addFlashAttribute("successMessage", "Đã xóa danh mục thành công.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    // ==================== ORDERS MANAGEMENT ====================

    @GetMapping("/orders")
    public String listOrders(@RequestParam(required = false) OrderStatus status,
                             @RequestParam(required = false) String phone,
                             Model model) {
        List<CustomerOrder> orders;
        if (phone != null && !phone.isBlank()) {
            orders = orderRepository.findByCustomerPhoneOrderByCreatedAtDesc(phone.trim());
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
        return "admin/order-detail";
    }

    @PostMapping("/orders/{id}/status")
    public String updateOrderStatus(@PathVariable Long id,
                                    @RequestParam OrderStatus status,
                                    @RequestParam(required = false, defaultValue = "detail") String returnTo,
                                    RedirectAttributes ra) {
        try {
            orderService.updateStatus(id, status);
            ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái đơn hàng sang: " + status.getLabel());
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        if ("list".equals(returnTo)) {
            return "redirect:/admin/orders";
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
        sb.append('\uFEFF'); // UTF-8 BOM for Microsoft Excel Vietnamese support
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

    // ==================== VOUCHERS CRUD ====================

    @GetMapping("/vouchers")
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

    @PostMapping("/vouchers/save")
    public String saveVoucher(@ModelAttribute Voucher voucher, RedirectAttributes ra) {
        try {
            voucherService.save(voucher);
            ra.addFlashAttribute("successMessage", "Đã lưu mã giảm giá \"" + voucher.getCode().toUpperCase() + "\" thành công!");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Lỗi lưu mã giảm giá (có thể mã đã tồn tại): " + ex.getMessage());
        }
        return "redirect:/admin/vouchers";
    }

    @PostMapping("/vouchers/{id}/toggle")
    public String toggleVoucher(@PathVariable Long id, RedirectAttributes ra) {
        voucherService.toggleActive(id);
        ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái mã giảm giá.");
        return "redirect:/admin/vouchers";
    }

    @PostMapping("/vouchers/{id}/delete")
    public String deleteVoucher(@PathVariable Long id, RedirectAttributes ra) {
        voucherService.delete(id);
        ra.addFlashAttribute("successMessage", "Đã xóa mã giảm giá.");
        return "redirect:/admin/vouchers";
    }

    private String csvEscape(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    // ==================== CUSTOMERS OVERVIEW ====================

    @GetMapping("/customers")
    public String listCustomers(@RequestParam(required = false) String keyword, Model model) {
        List<CustomerOrder> allOrders = orderRepository.findAllByOrderByCreatedAtDesc();
        Map<String, List<CustomerOrder>> grouped = new LinkedHashMap<>();
        for (CustomerOrder order : allOrders) {
            grouped.computeIfAbsent(order.getCustomerPhone(), k -> new ArrayList<>()).add(order);
        }

        String q = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<CustomerSummary> customers = new ArrayList<>();
        for (Map.Entry<String, List<CustomerOrder>> entry : grouped.entrySet()) {
            List<CustomerOrder> custOrders = entry.getValue();
            CustomerOrder latest = custOrders.get(0);
            long totalSpent = custOrders.stream()
                    .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                    .mapToLong(CustomerOrder::getTotalAmount)
                    .sum();
            if (!q.isEmpty()
                    && !latest.getCustomerName().toLowerCase(Locale.ROOT).contains(q)
                    && !latest.getCustomerPhone().toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            customers.add(new CustomerSummary(
                    latest.getCustomerName(),
                    latest.getCustomerPhone(),
                    latest.getCustomerAddress(),
                    custOrders.size(),
                    totalSpent,
                    latest.getCreatedAt()
            ));
        }

        model.addAttribute("activePage", "customers");
        model.addAttribute("customers", customers);
        model.addAttribute("keyword", keyword != null ? keyword : "");
        return "admin/customers";
    }

    // ==================== ADMIN ACCOUNT & PASSWORD ====================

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
        if (!admin.getPasswordHash().equals(AppUtils.hashPassword(currentPassword))) {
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

        admin.setPasswordHash(AppUtils.hashPassword(newPassword));
        adminUserRepository.save(admin);
        ra.addFlashAttribute("successMessage", "Đổi mật khẩu quản trị thành công!");
        return "redirect:/admin/account";
    }

    // ==================== VIETQR BANK CONFIG ====================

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

    private String storeUploadedImage(MultipartFile file) throws IOException {
        String original = file.getOriginalFilename();
        String ext = ".png";
        if (original != null && original.contains(".")) {
            String candidate = original.substring(original.lastIndexOf('.')).toLowerCase(Locale.ROOT);
            if (List.of(".png", ".jpg", ".jpeg", ".webp", ".gif", ".svg").contains(candidate)) {
                ext = candidate;
            }
        }
        Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
        String filename = "prod-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6) + ext;
        Files.copy(file.getInputStream(), uploadDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/" + filename;
    }
}
