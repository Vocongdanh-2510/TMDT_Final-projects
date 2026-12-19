package com.taphoaxanh.controller;

import com.taphoaxanh.config.AdminAuthInterceptor;
import com.taphoaxanh.dto.CartItem;
import com.taphoaxanh.dto.CheckoutForm;
import com.taphoaxanh.model.*;
import com.taphoaxanh.repository.CustomerRepository;
import com.taphoaxanh.repository.ProductReviewRepository;
import com.taphoaxanh.service.*;
import com.taphoaxanh.util.AppUtils;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
public class StoreController {

    private static final String RECENT_ORDERS_SESSION_KEY = "RECENT_ORDER_CODES";

    private final CatalogService catalogService;
    private final CartService cartService;
    private final OrderService orderService;
    private final VietQrService vietQrService;
    private final CustomerRepository customerRepository;
    private final VoucherService voucherService;
    private final ProductReviewRepository reviewRepository;

    public StoreController(CatalogService catalogService,
                           CartService cartService,
                           OrderService orderService,
                           VietQrService vietQrService,
                           CustomerRepository customerRepository,
                           VoucherService voucherService,
                           ProductReviewRepository reviewRepository) {
        this.catalogService = catalogService;
        this.cartService = cartService;
        this.orderService = orderService;
        this.vietQrService = vietQrService;
        this.customerRepository = customerRepository;
        this.voucherService = voucherService;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false, defaultValue = "featured") String sort,
                       Model model) {
        boolean isFiltering = (keyword != null && !keyword.isBlank())
                || categoryId != null
                || !"featured".equals(sort);

        model.addAttribute("categories", catalogService.findAllCategories());
        model.addAttribute("featuredProducts", catalogService.findFeaturedProducts());
        model.addAttribute("products", catalogService.searchStoreProducts(keyword, categoryId, sort));
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("isFiltering", isFiltering);

        if (categoryId != null) {
            catalogService.findCategoryById(categoryId)
                    .ifPresent(cat -> model.addAttribute("selectedCategory", cat));
        }

        return "store/index";
    }

    @GetMapping("/product/{id}")
    public String productDetail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Product product = catalogService.findProductById(id)
                .filter(Product::isActive)
                .orElse(null);
        if (product == null) {
            ra.addFlashAttribute("errorMessage", "Sản phẩm không tồn tại hoặc đã ngừng kinh doanh.");
            return "redirect:/";
        }
        List<ProductReview> reviews = reviewRepository.findByProductIdOrderByCreatedAtDesc(product.getId());
        double avgRating = reviews.isEmpty() ? 5.0
                : Math.round(reviews.stream().mapToInt(ProductReview::getRating).average().orElse(5.0) * 10.0) / 10.0;

        model.addAttribute("product", product);
        model.addAttribute("relatedProducts", catalogService.findRelatedProducts(product));
        model.addAttribute("reviews", reviews);
        model.addAttribute("averageRating", avgRating);
        return "store/product-detail";
    }

    @PostMapping("/product/{id}/review")
    public String submitReview(@PathVariable Long id,
                               @RequestParam int rating,
                               @RequestParam String comment,
                               HttpSession session,
                               RedirectAttributes ra) {
        Customer customer = getLoggedInCustomer(session);
        if (customer == null || !customer.isProfileComplete()) {
            ra.addFlashAttribute("infoMessage", "Vui lòng đăng nhập bằng SĐT để gửi đánh giá sản phẩm.");
            return "redirect:/login?next=/product/" + id;
        }
        Product product = catalogService.findProductById(id).orElse(null);
        if (product == null) {
            return "redirect:/";
        }
        if (comment == null || comment.isBlank()) {
            ra.addFlashAttribute("errorMessage", "Vui lòng nhập nội dung nhận xét.");
            return "redirect:/product/" + id;
        }
        reviewRepository.save(new ProductReview(product, customer.getFullName(), customer.getPhone(), rating, comment.trim()));
        ra.addFlashAttribute("successMessage", "Cảm ơn bạn đã gửi đánh giá sản phẩm!");
        return "redirect:/product/" + id;
    }

    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model) {
        List<CartItem> items = cartService.getItems(session);
        long totalAmount = cartService.getTotalAmount(session);
        model.addAttribute("cartItems", items);
        model.addAttribute("totalAmount", totalAmount);
        return "store/cart";
    }

    @GetMapping("/checkout")
    public String checkoutPage(HttpSession session, Model model, RedirectAttributes ra) {
        List<CartItem> items = cartService.getItems(session);
        if (items.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Giỏ hàng đang trống. Hãy chọn thêm sản phẩm nhé!");
            return "redirect:/cart";
        }

        Customer customer = getLoggedInCustomer(session);
        if (customer == null) {
            ra.addFlashAttribute("infoMessage", "Vui lòng đăng nhập bằng Số điện thoại & OTP để tự động lấy thông tin nhận hàng.");
            return "redirect:/login?next=/checkout";
        }
        if (!customer.isProfileComplete()) {
            ra.addFlashAttribute("infoMessage", "Vui lòng cập nhật Họ tên & Địa chỉ giao hàng trước khi thanh toán.");
            return "redirect:/account?setup=true&next=/checkout";
        }

        long totalAmount = cartService.getTotalAmount(session);
        String transferContent = AppUtils.toAsciiUpper(customer.getFullName()) + " THANH TOAN";

        model.addAttribute("customer", customer);
        model.addAttribute("cartItems", items);
        model.addAttribute("totalAmount", totalAmount);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("bankConfig", vietQrService.getActiveConfig());
        model.addAttribute("transferContent", transferContent);
        model.addAttribute("vietQrUrl", vietQrService.buildQrImageUrl(totalAmount, transferContent));
        model.addAttribute("activeVouchers", voucherService.findActiveVouchers());
        return "store/checkout";
    }

    @PostMapping("/checkout")
    public String submitCheckout(@RequestParam(defaultValue = "COD") PaymentMethod paymentMethod,
                                 @RequestParam(required = false) String note,
                                 @RequestParam(required = false) String voucherCode,
                                 HttpSession session,
                                 Model model,
                                 RedirectAttributes ra) {
        List<CartItem> items = cartService.getItems(session);
        if (items.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Giỏ hàng đang trống.");
            return "redirect:/cart";
        }

        Customer customer = getLoggedInCustomer(session);
        if (customer == null) {
            return "redirect:/login?next=/checkout";
        }
        if (!customer.isProfileComplete()) {
            return "redirect:/account?setup=true&next=/checkout";
        }

        CheckoutForm form = new CheckoutForm();
        form.setCustomerName(customer.getFullName());
        form.setCustomerPhone(customer.getPhone());
        form.setCustomerAddress(customer.getAddress());
        form.setPaymentMethod(paymentMethod);
        form.setNote(note);
        form.setVoucherCode(voucherCode);

        try {
            CustomerOrder order = orderService.placeOrder(form, session);
            rememberSessionOrder(session, order.getOrderCode());
            return "redirect:/order-success/" + order.getOrderCode();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            long totalAmount = cartService.getTotalAmount(session);
            String transferContent = AppUtils.toAsciiUpper(customer.getFullName()) + " THANH TOAN";
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("customer", customer);
            model.addAttribute("cartItems", items);
            model.addAttribute("totalAmount", totalAmount);
            model.addAttribute("paymentMethods", PaymentMethod.values());
            model.addAttribute("bankConfig", vietQrService.getActiveConfig());
            model.addAttribute("transferContent", transferContent);
            model.addAttribute("vietQrUrl", vietQrService.buildQrImageUrl(totalAmount, transferContent));
            model.addAttribute("activeVouchers", voucherService.findActiveVouchers());
            return "store/checkout";
        }
    }

    @GetMapping("/order-success/{orderCode}")
    public String orderSuccess(@PathVariable String orderCode, HttpSession session, Model model, RedirectAttributes ra) {
        CustomerOrder order = orderService.findByOrderCode(orderCode).orElse(null);
        if (order == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng.");
            return "redirect:/";
        }
        assertOrderAccessAllowed(order, session);

        String transferContent = AppUtils.toAsciiUpper(order.getCustomerName()) + " " + order.getOrderCode();
        model.addAttribute("order", order);
        model.addAttribute("bankConfig", vietQrService.getActiveConfig());
        model.addAttribute("transferContent", transferContent);
        model.addAttribute("vietQrUrl", vietQrService.buildQrImageUrl(order.getTotalAmount(), transferContent));
        return "store/order-success";
    }

    @GetMapping("/orders/{orderCode}/invoice")
    public String customerInvoice(@PathVariable String orderCode, HttpSession session, Model model, RedirectAttributes ra) {
        CustomerOrder order = orderService.findByOrderCode(orderCode).orElse(null);
        if (order == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy hóa đơn.");
            return "redirect:/";
        }
        assertOrderAccessAllowed(order, session);

        String transferContent = AppUtils.toAsciiUpper(order.getCustomerName()) + " " + order.getOrderCode();
        model.addAttribute("order", order);
        model.addAttribute("bankConfig", vietQrService.getActiveConfig());
        model.addAttribute("transferContent", transferContent);
        model.addAttribute("vietQrUrl", vietQrService.buildQrImageUrl(order.getTotalAmount(), transferContent));
        return "admin/invoice";
    }

    /**
     * Privacy-compliant Order Tracking (BVDLCN / IDOR safe):
     * - Logged-in customers automatically see their own orders (with optional orderCode filter).
     * - Unauthenticated guests must supply BOTH exact orderCode AND matching phone number.
     */
    @GetMapping("/orders/track")
    public String trackOrders(@RequestParam(required = false) String orderCode,
                              @RequestParam(required = false) String phone,
                              HttpSession session,
                              Model model) {
        Customer customer = getLoggedInCustomer(session);
        model.addAttribute("orderCode", orderCode != null ? orderCode : "");
        model.addAttribute("phone", phone != null ? phone : "");

        if (customer != null) {
            List<CustomerOrder> myOrders = orderService.findOrdersForCustomer(customer.getPhone(), orderCode);
            model.addAttribute("orders", myOrders);
            model.addAttribute("searched", true);
            model.addAttribute("isLoggedInCustomer", true);
            return "store/order-track";
        }

        model.addAttribute("isLoggedInCustomer", false);
        if (orderCode != null && !orderCode.isBlank() && phone != null && !phone.isBlank()) {
            List<CustomerOrder> found = orderService.trackOrderForGuest(orderCode, phone)
                    .map(o -> {
                        rememberSessionOrder(session, o.getOrderCode());
                        return List.of(o);
                    })
                    .orElse(List.of());
            model.addAttribute("orders", found);
            model.addAttribute("searched", true);
        } else {
            if ((orderCode != null && !orderCode.isBlank()) || (phone != null && !phone.isBlank())) {
                model.addAttribute("errorMessage",
                        "Để bảo vệ thông tin cá nhân, vui lòng nhập đồng thời cả Mã đơn hàng và Số điện thoại đặt hàng (hoặc Đăng nhập OTP).");
            }
            model.addAttribute("orders", List.of());
            model.addAttribute("searched", false);
        }
        return "store/order-track";
    }

    private void assertOrderAccessAllowed(CustomerOrder order, HttpSession session) {
        if (session == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem đơn hàng này.");
        }
        if (session.getAttribute(AdminAuthInterceptor.ADMIN_SESSION_KEY) != null) {
            return;
        }
        Customer customer = getLoggedInCustomer(session);
        if (customer != null && customer.getPhone().equals(order.getCustomerPhone())) {
            return;
        }
        Object recentObj = session.getAttribute(RECENT_ORDERS_SESSION_KEY);
        if (recentObj instanceof Set<?> codes && codes.contains(order.getOrderCode().toUpperCase())) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền truy cập thông tin đơn hàng này.");
    }

    @SuppressWarnings("unchecked")
    private void rememberSessionOrder(HttpSession session, String orderCode) {
        Object attr = session.getAttribute(RECENT_ORDERS_SESSION_KEY);
        Set<String> codes;
        if (attr instanceof Set<?>) {
            codes = (Set<String>) attr;
        } else {
            codes = new HashSet<>();
            session.setAttribute(RECENT_ORDERS_SESSION_KEY, codes);
        }
        codes.add(orderCode.toUpperCase());
    }

    private Customer getLoggedInCustomer(HttpSession session) {
        if (session == null) {
            return null;
        }
        Object idObj = session.getAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY);
        if (idObj instanceof Long id) {
            return customerRepository.findById(id).orElse(null);
        }
        return null;
    }
}
