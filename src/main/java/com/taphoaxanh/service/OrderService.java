package com.taphoaxanh.service;

import com.taphoaxanh.dto.CartItem;
import com.taphoaxanh.dto.CheckoutForm;
import com.taphoaxanh.model.*;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.CustomerRepository;
import com.taphoaxanh.repository.ProductRepository;
import com.taphoaxanh.repository.ShipperRepository;
import com.taphoaxanh.util.AppUtils;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {

    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CustomerOrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final CartService cartService;
    private final VoucherService voucherService;
    private final XuService xuService;
    private final DeliveryEstimateService deliveryEstimateService;
    private final ShipperRepository shipperRepository;

    public OrderService(CustomerOrderRepository orderRepository,
                        ProductRepository productRepository,
                        CustomerRepository customerRepository,
                        CartService cartService,
                        VoucherService voucherService,
                        XuService xuService,
                        DeliveryEstimateService deliveryEstimateService,
                        ShipperRepository shipperRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.cartService = cartService;
        this.voucherService = voucherService;
        this.xuService = xuService;
        this.deliveryEstimateService = deliveryEstimateService;
        this.shipperRepository = shipperRepository;
    }

    @Transactional
    public CustomerOrder placeOrder(CheckoutForm form, HttpSession session) {
        List<CartItem> cartItems = cartService.getItems(session);
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Giỏ hàng của bạn đang trống. Vui lòng chọn sản phẩm trước khi thanh toán.");
        }

        String normalizedPhone = AppUtils.normalizePhone(form.getCustomerPhone());
        if (form.getCustomerName() == null || form.getCustomerName().trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập họ tên người nhận hàng.");
        }
        if (!AppUtils.isValidVietnamPhone(normalizedPhone)) {
            throw new IllegalArgumentException("Số điện thoại người nhận không hợp lệ (VD: 0901234567).");
        }
        if (form.getCustomerAddress() == null || form.getCustomerAddress().trim().length() < 10) {
            throw new IllegalArgumentException("Địa chỉ giao hàng quá ngắn (vui lòng nhập tối thiểu 10 ký tự).");
        }

        CustomerOrder order = new CustomerOrder();
        order.setOrderCode(generateUniqueOrderCode());
        order.setCustomerName(form.getCustomerName().trim());
        order.setCustomerPhone(normalizedPhone);
        order.setCustomerAddress(form.getCustomerAddress().trim());
        order.setNote(form.getNote() != null ? form.getNote().trim() : "");
        order.setPaymentMethod(form.getPaymentMethod());
        order.setDeliveryMethod(form.getDeliveryMethod());
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus(PaymentStatus.UNPAID);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        DeliveryEstimateService.DeliveryEstimate eta = deliveryEstimateService.estimate(
                order.getCustomerAddress(), order.getDeliveryMethodValue());
        order.setEstimatedDistanceKm(eta.distanceKm());
        order.setEstimatedMinutes(eta.estimatedMinutes());
        order.setEstimatedDeliveryAt(eta.estimatedDeliveryAt());

        long subtotal = 0;
        for (CartItem cartItem : cartItems) {
            Product product = productRepository.findById(cartItem.getProductId())
                    .orElseThrow(() -> new IllegalStateException("Sản phẩm không tồn tại: " + cartItem.getProductName()));

            int updatedRows = productRepository.decrementStockIfAvailable(product.getId(), cartItem.getQuantity());
            if (updatedRows == 0) {
                throw new IllegalStateException("Sản phẩm \"" + product.getName() + "\" không đủ số lượng tồn kho (hiện còn "
                        + product.getStock() + " " + product.getUnit() + ").");
            }

            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setProductUnit(product.getUnit());
            item.setProductImage(product.getImageUrl());
            item.setUnitPrice(product.getPrice());
            item.setQuantity(cartItem.getQuantity());
            item.setSubtotal(product.getPrice() * cartItem.getQuantity());
            order.addItem(item);
            subtotal += item.getSubtotal();
        }

        order.setSubtotalAmount(subtotal);
        long shippingFee = form.getDeliveryMethod().calculateFee(subtotal);
        order.setShippingFee(shippingFee);

        // Layer 1: Voucher discount
        long voucherDiscount = 0;
        if (form.getVoucherCode() != null && !form.getVoucherCode().isBlank()) {
            Voucher voucher = voucherService.validateAndGet(form.getVoucherCode(), subtotal, normalizedPhone);
            voucherDiscount = voucher.calculateDiscount(subtotal);
            order.setVoucherCode(voucher.getCode());
            voucherService.markUsed(voucher);
        }
        order.setDiscountAmount(voucherDiscount);

        // Layer 2: Tạp Hóa Xu multi-tier discount (1 Xu = 1₫)
        long afterVoucher = Math.max(0, subtotal - voucherDiscount);
        long xuUsed = 0;
        if (form.getXuToUse() > 0) {
            Customer customer = customerRepository.findByPhone(order.getCustomerPhone()).orElse(null);
            xuUsed = xuService.spendXu(customer, form.getXuToUse(), afterVoucher, order.getOrderCode());
        }
        order.setXuUsed(xuUsed);

        long grandTotal = Math.max(0, afterVoucher - xuUsed) + shippingFee;
        order.setTotalAmount(grandTotal);
        CustomerOrder saved = orderRepository.save(order);
        cartService.clearCart(session);
        return saved;
    }

    public List<CustomerOrder> findAllOrders(OrderStatus statusFilter) {
        if (statusFilter != null) {
            return orderRepository.findByStatusOrderByCreatedAtDesc(statusFilter);
        }
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    public Optional<CustomerOrder> findById(Long id) {
        return orderRepository.findById(id);
    }

    public Optional<CustomerOrder> findByOrderCode(String orderCode) {
        return orderRepository.findByOrderCodeIgnoreCase(orderCode);
    }

    public Optional<CustomerOrder> trackOrderForGuest(String orderCode, String phone) {
        if (orderCode == null || orderCode.isBlank() || phone == null || phone.isBlank()) {
            return Optional.empty();
        }
        String normPhone = AppUtils.normalizePhone(phone);
        return orderRepository.findByOrderCodeIgnoreCaseAndCustomerPhone(orderCode.trim(), normPhone);
    }

    public List<CustomerOrder> findOrdersForCustomer(String phone, String orderCodeFilter) {
        String normPhone = AppUtils.normalizePhone(phone);
        if (orderCodeFilter != null && !orderCodeFilter.isBlank()) {
            return orderRepository.findByOrderCodeIgnoreCaseAndCustomerPhone(orderCodeFilter.trim(), normPhone)
                    .map(List::of)
                    .orElse(List.of());
        }
        return orderRepository.findByCustomerPhoneOrderByCreatedAtDesc(normPhone);
    }

    @Transactional
    public CustomerOrder cancelOrderByCustomer(CustomerOrder order, String reason) {
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException("Chỉ có thể tự hủy đơn khi đơn đang ở trạng thái Chờ xác nhận.");
        }
        order.setCancelReason(reason != null && !reason.isBlank() ? reason.trim() : "Khách hàng tự hủy đơn");
        return updateStatus(order.getId(), OrderStatus.CANCELLED, null);
    }

    @Transactional
    public CustomerOrder requestReturn(CustomerOrder order, String reason, String refundMethod, String note) {
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new IllegalStateException("Chỉ có thể gửi yêu cầu đổi trả/hoàn tiền cho đơn hàng đã Hoàn thành.");
        }
        order.setReturnReason(reason != null ? reason.trim() : "Sản phẩm không đúng mô tả");
        order.setRefundMethod("BANK".equalsIgnoreCase(refundMethod) ? "BANK" : "XU");
        order.setReturnNote(note != null ? note.trim() : "");
        order.setStatus(OrderStatus.RETURN_REQUESTED);
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    @Transactional
    public CustomerOrder updateStatus(Long orderId, OrderStatus newStatus) {
        return updateStatus(orderId, newStatus, null);
    }

    @Transactional
    public CustomerOrder updateStatus(Long orderId, OrderStatus newStatus, String shippingCarrier) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId));

        if (shippingCarrier != null && !shippingCarrier.isBlank()) {
            order.setShippingCarrier(shippingCarrier.trim());
        }

        OrderStatus oldStatus = order.getStatus();
        if (oldStatus == newStatus) {
            return orderRepository.save(order);
        }

        if (!oldStatus.canTransitionTo(newStatus)) {
            throw new IllegalStateException("Không thể chuyển trạng thái đơn từ \"" + oldStatus.getLabel()
                    + "\" sang \"" + newStatus.getLabel() + "\".");
        }

        // Restore stock, voucher quota & spent Xu when cancelled or returned
        if (newStatus == OrderStatus.CANCELLED || newStatus == OrderStatus.RETURNED) {
            for (OrderItem item : order.getItems()) {
                if (item.getProduct() != null) {
                    productRepository.incrementStock(item.getProduct().getId(), item.getQuantity());
                }
            }
            if (newStatus == OrderStatus.CANCELLED) {
                voucherService.releaseUsage(order.getVoucherCode());
                if (order.getXuUsedValue() > 0) {
                    xuService.creditXu(order.getCustomerPhone(), order.getXuUsedValue(), "REFUND",
                            "Hoàn Tạp Hóa Xu do hủy đơn " + order.getOrderCode());
                }
            }
            if (newStatus == OrderStatus.RETURNED && "XU".equalsIgnoreCase(order.getRefundMethod())) {
                xuService.creditXu(order.getCustomerPhone(), order.getTotalAmount(), "REFUND",
                        "Hoàn tiền đơn trả hàng " + order.getOrderCode() + " vào ví Tạp Hóa Xu");
            }
        }

        // Auto-mark COD orders as PAID when COMPLETED
        if (newStatus == OrderStatus.COMPLETED
                && order.getPaymentMethod() == PaymentMethod.COD
                && order.getPaymentStatusValue() == PaymentStatus.UNPAID) {
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setPaidAt(LocalDateTime.now());
        }
        // Auto-mark REFUNDED when a paid order is RETURNED
        if (newStatus == OrderStatus.RETURNED && order.getPaymentStatusValue() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }

        // Reward 1% Tạp Hóa Xu when an order transitions to COMPLETED for the first time
        if (oldStatus == OrderStatus.SHIPPING && newStatus == OrderStatus.COMPLETED && order.getXuEarnedValue() == 0) {
            long rewardXu = Math.max(100L, Math.round(order.getTotalAmount() * 0.01));
            order.setXuEarned(rewardXu);
            xuService.creditXu(order.getCustomerPhone(), rewardXu, "ORDER_REWARD",
                    "Thưởng 1% Tạp Hóa Xu cho đơn hàng hoàn thành " + order.getOrderCode());
        }

        if (newStatus == OrderStatus.SHIPPING && order.getShippedAt() == null) {
            order.setShippedAt(LocalDateTime.now());
        }
        if (newStatus == OrderStatus.COMPLETED && order.getDeliveredAt() == null) {
            order.setDeliveredAt(LocalDateTime.now());
        }

        order.setStatus(newStatus);
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    @Transactional
    public CustomerOrder assignShipper(Long orderId, Long shipperId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId));
        if (shipperId == null) {
            order.setShipperId(null);
            order.setShipperName(null);
        } else {
            Shipper shipper = shipperRepository.findById(shipperId)
                    .filter(Shipper::isActive)
                    .orElseThrow(() -> new IllegalArgumentException("Nhân viên giao hàng không tồn tại hoặc đã khóa."));
            order.setShipperId(shipper.getId());
            order.setShipperName(shipper.getFullName() + " (" + shipper.getPhone() + ")");
            order.setShippingCarrier("Shipper nội bộ: " + shipper.getFullName());
        }
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    @Transactional
    public CustomerOrder shipperUpdateDelivery(Long orderId, Long shipperId, OrderStatus targetStatus, String failReason) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId));
        if (order.getShipperId() == null || !order.getShipperId().equals(shipperId)) {
            throw new IllegalStateException("Bạn không được phân công giao đơn hàng này.");
        }
        if (targetStatus == OrderStatus.SHIPPING || targetStatus == OrderStatus.COMPLETED) {
            return updateStatus(orderId, targetStatus, order.getShippingCarrier());
        }
        if (targetStatus == OrderStatus.CANCELLED) {
            order.setDeliveryFailReason(failReason != null && !failReason.isBlank()
                    ? failReason.trim() : "Khách không nghe máy / giao hàng thất bại");
            order.setCancelReason("Shipper báo giao thất bại: " + order.getDeliveryFailReason());
            return updateStatus(orderId, OrderStatus.CANCELLED, order.getShippingCarrier());
        }
        throw new IllegalStateException("Thao tác giao hàng không hợp lệ.");
    }

    @Transactional
    public CustomerOrder updatePaymentStatus(Long orderId, PaymentStatus newPaymentStatus, String paymentReference) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId));
        order.setPaymentStatus(newPaymentStatus);
        if (newPaymentStatus == PaymentStatus.PAID && order.getPaidAt() == null) {
            order.setPaidAt(LocalDateTime.now());
        }
        if (paymentReference != null && !paymentReference.isBlank()) {
            order.setPaymentReference(paymentReference.trim());
        }
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    private String generateUniqueOrderCode() {
        String datePart = LocalDateTime.now().format(CODE_DATE_FMT);
        String code;
        do {
            int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
            code = "THX-" + datePart + "-" + rand;
        } while (orderRepository.findByOrderCodeIgnoreCase(code).isPresent());
        return code;
    }
}
