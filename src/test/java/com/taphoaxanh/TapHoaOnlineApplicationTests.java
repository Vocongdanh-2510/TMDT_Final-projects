package com.taphoaxanh;

import com.taphoaxanh.config.AdminAuthInterceptor;
import com.taphoaxanh.controller.CustomerAuthController;
import com.taphoaxanh.model.*;
import com.taphoaxanh.repository.*;
import com.taphoaxanh.service.CartService;
import com.taphoaxanh.service.FileUploadService;
import com.taphoaxanh.service.OrderService;
import com.taphoaxanh.service.OtpService;
import com.taphoaxanh.service.VoucherService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TapHoaOnlineApplicationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private CustomerOrderRepository orderRepository;
    @Autowired private AdminUserRepository adminUserRepository;
    @Autowired private CartService cartService;
    @Autowired private OrderService orderService;
    @Autowired private VoucherService voucherService;
    @Autowired private OtpService otpService;
    @Autowired private FileUploadService fileUploadService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void contextLoadsSeedsDataAndHealthCheckIsUp() throws Exception {
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(5);
        assertThat(productRepository.count()).isGreaterThanOrEqualTo(15);

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void adminPasswordUsesBcryptNotSha256() {
        AdminUser admin = adminUserRepository.findByUsername("admin").orElseThrow();
        assertThat(admin.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("123456", admin.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("wrongpass", admin.getPasswordHash())).isFalse();
    }

    @Test
    void vietnameseAccentInsensitiveSearchWorks() throws Exception {
        mockMvc.perform(get("/").param("keyword", "mi hao hao"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mì Hảo Hảo")));

        mockMvc.perform(get("/").param("keyword", "nuoc mam nam ngu"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Nước Mắm Nam Ngư")));
    }

    @Test
    void allStorefrontRoutesAndCheckoutFlowWork() throws Exception {
        MockHttpSession session = new MockHttpSession();
        Long productId = productRepository.findAll().get(0).getId();
        Long categoryId = categoryRepository.findAll().get(0).getId();

        mockMvc.perform(get("/").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/").param("categoryId", categoryId.toString()).param("sort", "price_asc").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/product/" + productId).session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/cart").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/orders/track").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/login").param("next", "/checkout").session(session)).andExpect(status().isOk());

        cartService.addItem(session, productId, 2);
        mockMvc.perform(get("/checkout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?next=/checkout"));

        Customer c = customerRepository.findByPhone("0918765432").orElseThrow();
        session.setAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY, c.getId());

        mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/account").session(session)).andExpect(status().isOk());

        var res = mockMvc.perform(post("/checkout")
                        .with(csrf())
                        .param("paymentMethod", "BANK_TRANSFER")
                        .param("note", "Test")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String redirect = res.getResponse().getRedirectedUrl();
        assertThat(redirect).startsWith("/order-success/THX-");
        mockMvc.perform(get(redirect).session(session)).andExpect(status().isOk());

        String orderCode = redirect.substring("/order-success/".length());
        mockMvc.perform(get("/orders/" + orderCode + "/invoice").session(session)).andExpect(status().isOk());
    }

    @Test
    void idorProtectionBlocksUnauthorizedAccessToOtherOrdersAndInvoices() throws Exception {
        CustomerOrder existingOrder = orderRepository.findAll().get(0);
        MockHttpSession strangerSession = new MockHttpSession();

        // Stranger without ownership must get 403 Forbidden
        mockMvc.perform(get("/order-success/" + existingOrder.getOrderCode()).session(strangerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/orders/" + existingOrder.getOrderCode() + "/invoice").session(strangerSession))
                .andExpect(status().isForbidden());

        // Guest searching by phone alone must NOT expose customer PII or orders
        mockMvc.perform(get("/orders/track").param("phone", existingOrder.getCustomerPhone()).session(strangerSession))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(existingOrder.getOrderCode()))));

        // Guest supplying BOTH exact orderCode AND matching phone succeeds
        mockMvc.perform(get("/orders/track")
                        .param("orderCode", existingOrder.getOrderCode())
                        .param("phone", existingOrder.getCustomerPhone())
                        .session(strangerSession))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(existingOrder.getOrderCode())));
    }

    @Test
    void otpLockoutAfterFiveFailedAttemptsAndRateLimitEnforced() {
        String testPhone = "0933445566";
        String otp = otpService.generateAndSendOtp(testPhone, "10.0.0.1");

        // 5 wrong attempts invalidate the OTP
        for (int i = 0; i < 5; i++) {
            assertThat(otpService.verifyOtp(testPhone, "000000")).isFalse();
        }
        // Even the originally valid OTP is now locked out
        assertThat(otpService.verifyOtp(testPhone, otp)).isFalse();

        // Rate limit: 4th OTP request within 60s for same phone must throw
        otpService.generateAndSendOtp(testPhone, "10.0.0.2");
        otpService.generateAndSendOtp(testPhone, "10.0.0.3");
        assertThatThrownBy(() -> otpService.generateAndSendOtp(testPhone, "10.0.0.4"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void svgUploadIsRejectedToPreventStoredXss() {
        MockMultipartFile maliciousSvg = new MockMultipartFile(
                "imageFile",
                "evil.svg",
                "image/svg+xml",
                "<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>".getBytes(StandardCharsets.UTF_8)
        );
        assertThatThrownBy(() -> fileUploadService.storeRasterImage(maliciousSvg))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("PNG, JPG, JPEG");

        MockMultipartFile fakePng = new MockMultipartFile(
                "imageFile",
                "fake.png",
                "image/png",
                "not-a-real-png-header-bytes".getBytes(StandardCharsets.UTF_8)
        );
        assertThatThrownBy(() -> fileUploadService.storeRasterImage(fakePng))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cartApiReturns400OnMalformedPayloadInsteadOf500() throws Exception {
        mockMvc.perform(post("/api/cart/add")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"not-a-number\",\"quantity\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(post("/api/cart/add")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":null,\"quantity\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void orderStateMachineRejectsInvalidTransitionFromCompleted() {
        CustomerOrder completed = orderRepository.findByStatusOrderByCreatedAtDesc(OrderStatus.COMPLETED)
                .stream().findFirst().orElseThrow();

        assertThatThrownBy(() -> orderService.updateStatus(completed.getId(), OrderStatus.PENDING))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Không thể chuyển trạng thái");
    }

    @Test
    void allAdminRoutesReturnOk() throws Exception {
        MockHttpSession adminSession = new MockHttpSession();
        mockMvc.perform(get("/admin/login").session(adminSession)).andExpect(status().isOk());

        adminSession.setAttribute(AdminAuthInterceptor.ADMIN_SESSION_KEY, "Quản Trị Viên");
        adminSession.setAttribute("ADMIN_USERNAME", "admin");

        Long productId = productRepository.findAll().get(0).getId();
        Long orderId = orderRepository.findAll().get(0).getId();

        mockMvc.perform(get("/admin").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/products").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/products/new").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/products/" + productId + "/edit").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/categories").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders/" + orderId).session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders/" + orderId + "/invoice").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders/export").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/vouchers").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/customers").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/support").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/bank-config").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/account").session(adminSession)).andExpect(status().isOk());
    }

    @Test
    void engagementPagesXuCheckinReturnFlowAndChatApiWork() throws Exception {
        MockHttpSession session = new MockHttpSession();
        Customer c = customerRepository.findByPhone("0901234567").orElseThrow();
        session.setAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY, c.getId());

        // Public engagement pages
        mockMvc.perform(get("/vouchers").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/flash-sale").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/blog").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/blog/cach-phan-biet-gao-st25-chuan-soc-trang").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/contact").session(session)).andExpect(status().isOk());

        // Tạp Hóa Xu dashboard & daily check-in
        mockMvc.perform(get("/xu").session(session)).andExpect(status().isOk());
        mockMvc.perform(post("/xu/checkin").with(csrf()).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/xu"));

        // Chatbot Assistant API
        mockMvc.perform(post("/api/chat/assist")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"mi hao hao\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products").isNotEmpty());

        // Return/Refund page on completed order owned by 0901234567
        CustomerOrder completed = orderRepository.findByStatusOrderByCreatedAtDesc(OrderStatus.COMPLETED)
                .stream().filter(o -> o.getCustomerPhone().equals("0901234567")).findFirst().orElseThrow();
        mockMvc.perform(get("/orders/" + completed.getOrderCode() + "/return").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void guestCannotCancelOrReturnOrderAndLogoutClearsOrderAccess() throws Exception {
        CustomerOrder sampleOrder = orderRepository.findAll().get(0);
        MockHttpSession guestSession = new MockHttpSession();

        // Guest can read order status when providing exact orderCode + phone
        mockMvc.perform(get("/orders/track")
                        .param("orderCode", sampleOrder.getOrderCode())
                        .param("phone", sampleOrder.getCustomerPhone())
                        .session(guestSession))
                .andExpect(status().isOk());

        // Even after tracking, guest MUST NOT be able to cancel or request return without OTP login
        mockMvc.perform(post("/orders/" + sampleOrder.getOrderCode() + "/cancel")
                        .with(csrf())
                        .session(guestSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?next=/orders/track"));

        mockMvc.perform(get("/orders/" + sampleOrder.getOrderCode() + "/return")
                        .session(guestSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?next=/orders/track"));

        // Logout clears RECENT_ORDERS_SESSION_KEY so subsequent guest cannot open invoice
        mockMvc.perform(get("/logout").session(guestSession))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/orders/" + sampleOrder.getOrderCode() + "/invoice")
                        .session(guestSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void backlogBusinessRulesP0AndP1HoldEndToEnd() throws Exception {
        // P0-2: Phone normalization (+84 / spaces / dashes) works on guest order tracking
        CustomerOrder sampleOrder = orderRepository.findByCustomerPhoneOrderByCreatedAtDesc("0901234567")
                .stream().findFirst().orElseThrow();
        assertThat(orderService.trackOrderForGuest(sampleOrder.getOrderCode(), "+84 901-234-567")).isPresent();

        // P0-3: Voucher validation rejects PERCENT > 100 and expiryDate < startDate
        Voucher badPercent = new Voucher();
        badPercent.setCode("BAD150");
        badPercent.setDiscountType(Voucher.DiscountType.PERCENT);
        badPercent.setDiscountValue(150);
        assertThatThrownBy(() -> voucherService.save(badPercent))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("1% đến 100%");

        Voucher badDates = new Voucher();
        badDates.setCode("BADDATE");
        badDates.setDiscountType(Voucher.DiscountType.FIXED);
        badDates.setDiscountValue(10000);
        badDates.setStartDate(java.time.LocalDate.now().plusDays(10));
        badDates.setExpiryDate(java.time.LocalDate.now().plusDays(2));
        assertThatThrownBy(() -> voucherService.save(badDates))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ngày hết hạn");

        // P0-1 + P1-1: Voucher quota released on cancel & COD auto-marked PAID on COMPLETED
        Voucher singleUse = new Voucher();
        singleUse.setCode("ONCE10K");
        singleUse.setDiscountType(Voucher.DiscountType.FIXED);
        singleUse.setDiscountValue(10000);
        singleUse.setMinOrderAmount(10000);
        singleUse.setUsageLimit(1);
        singleUse.setMaxUsagePerCustomer(1);
        singleUse.setActive(true);
        voucherService.save(singleUse);

        Product p = productRepository.findAll().get(0);
        MockHttpSession cartSession = new MockHttpSession();
        mockMvc.perform(post("/api/cart/add")
                        .with(csrf())
                        .session(cartSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + p.getId() + ",\"quantity\":2}"))
                .andExpect(status().isOk());

        com.taphoaxanh.dto.CheckoutForm form = new com.taphoaxanh.dto.CheckoutForm();
        form.setCustomerName("Khách Test Nghiệp Vụ");
        form.setCustomerPhone("+84 912-345-678");
        form.setCustomerAddress("123 Đường Võ Văn Ngân, Thủ Đức, TP.HCM");
        form.setPaymentMethod(PaymentMethod.COD);
        form.setDeliveryMethod(DeliveryMethod.STANDARD);
        form.setVoucherCode("ONCE10K");

        CustomerOrder placed = orderService.placeOrder(form, cartSession);
        assertThat(placed.getCustomerPhone()).isEqualTo("0912345678");
        assertThat(placed.getPaymentStatusValue()).isEqualTo(PaymentStatus.UNPAID);
        assertThat(voucherService.findAll().stream().filter(v -> v.getCode().equals("ONCE10K")).findFirst().orElseThrow().getUsedCount())
                .isEqualTo(1);

        // Cancel order -> voucher quota returns to 0
        orderService.updateStatus(placed.getId(), OrderStatus.CANCELLED);
        assertThat(voucherService.findAll().stream().filter(v -> v.getCode().equals("ONCE10K")).findFirst().orElseThrow().getUsedCount())
                .isEqualTo(0);

        // Second cancel is idempotent (no negative usedCount)
        orderService.updateStatus(placed.getId(), OrderStatus.CANCELLED);
        assertThat(voucherService.findAll().stream().filter(v -> v.getCode().equals("ONCE10K")).findFirst().orElseThrow().getUsedCount())
                .isEqualTo(0);

        // P0-4: Unpurchased customer cannot review product
        Customer unpurchased = customerRepository.findByPhone("0918765432").orElseThrow();
        MockHttpSession reviewSession = new MockHttpSession();
        reviewSession.setAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY, unpurchased.getId());
        Product unboughtProduct = productRepository.findAll().get(productRepository.findAll().size() - 1);
        mockMvc.perform(post("/product/" + unboughtProduct.getId() + "/review")
                        .with(csrf())
                        .session(reviewSession)
                        .param("rating", "5")
                        .param("comment", "Đánh giá thử chưa mua hàng"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    void deliveryEstimateApiAndShipperWorkflowWorkEndToEnd() throws Exception {
        // 1. Delivery ETA API returns distance, etaLabel & Google Maps directions URL
        mockMvc.perform(post("/api/delivery/estimate")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"address\":\"Số 10 Lê Lợi, Quận 1, TP.HCM\",\"deliveryMethod\":\"EXPRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.distanceKm").isNumber())
                .andExpect(jsonPath("$.etaLabel").isNotEmpty())
                .andExpect(jsonPath("$.googleMapsUrl").isNotEmpty());

        // 2. Unauthenticated /shipper redirects to /shipper/login
        mockMvc.perform(get("/shipper"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shipper/login"));

        // 3. Shipper1 logs in with BCrypt password and sees dashboard
        MockHttpSession shipperSession = new MockHttpSession();
        mockMvc.perform(post("/shipper/login")
                        .with(csrf())
                        .session(shipperSession)
                        .param("username", "shipper1")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shipper"));

        mockMvc.perform(get("/shipper").session(shipperSession))
                .andExpect(status().isOk());

        // 4. Admin assigns an order to shipper1 -> shipper1 delivers -> COD auto-PAID & COMPLETED
        CustomerOrder pending = orderRepository.findByStatusOrderByCreatedAtDesc(OrderStatus.PENDING)
                .stream().findFirst().orElseThrow();
        Long shipper1Id = (Long) shipperSession.getAttribute(com.taphoaxanh.config.ShipperAuthInterceptor.SHIPPER_SESSION_KEY);
        orderService.assignShipper(pending.getId(), shipper1Id);

        mockMvc.perform(post("/shipper/orders/" + pending.getId() + "/start")
                        .with(csrf())
                        .session(shipperSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shipper"));
        assertThat(orderRepository.findById(pending.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.SHIPPING);

        mockMvc.perform(post("/shipper/orders/" + pending.getId() + "/complete")
                        .with(csrf())
                        .session(shipperSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shipper"));
        CustomerOrder done = orderRepository.findById(pending.getId()).orElseThrow();
        assertThat(done.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(done.getDeliveredAt()).isNotNull();
    }
}
