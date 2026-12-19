package com.taphoaxanh.service;

import com.taphoaxanh.dto.CartItem;
import com.taphoaxanh.dto.CheckoutForm;
import com.taphoaxanh.model.CustomerOrder;
import com.taphoaxanh.model.OrderItem;
import com.taphoaxanh.model.OrderStatus;
import com.taphoaxanh.model.Product;
import com.taphoaxanh.model.Voucher;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.ProductRepository;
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
    private final CartService cartService;
    private final VoucherService voucherService;

    public OrderService(CustomerOrderRepository orderRepository,
                        ProductRepository productRepository,
                        CartService cartService,
                        VoucherService voucherService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.cartService = cartService;
        this.voucherService = voucherService;
    }

    @Transactional
    public CustomerOrder placeOrder(CheckoutForm form, HttpSession session) {
        List<CartItem> cartItems = cartService.getItems(session);
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Giỏ hàng của bạn đang trống. Vui lòng chọn sản phẩm trước khi thanh toán.");
        }

        CustomerOrder order = new CustomerOrder();
        order.setOrderCode(generateUniqueOrderCode());
        order.setCustomerName(form.getCustomerName().trim());
        order.setCustomerPhone(form.getCustomerPhone().trim());
        order.setCustomerAddress(form.getCustomerAddress().trim());
        order.setNote(form.getNote() != null ? form.getNote().trim() : "");
        order.setPaymentMethod(form.getPaymentMethod());
        order.setStatus(OrderStatus.PENDING);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        long total = 0;
        for (CartItem cartItem : cartItems) {
            Product product = productRepository.findById(cartItem.getProductId())
                    .orElseThrow(() -> new IllegalStateException("Sản phẩm không tồn tại: " + cartItem.getProductName()));

            if (product.getStock() < cartItem.getQuantity()) {
                throw new IllegalStateException("Sản phẩm \"" + product.getName() + "\" chỉ còn "
                        + product.getStock() + " " + product.getUnit() + " trong kho.");
            }

            // Deduct stock automatically
            product.setStock(product.getStock() - cartItem.getQuantity());
            productRepository.save(product);

            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setProductUnit(product.getUnit());
            item.setProductImage(product.getImageUrl());
            item.setUnitPrice(product.getPrice());
            item.setQuantity(cartItem.getQuantity());
            item.setSubtotal(product.getPrice() * cartItem.getQuantity());
            order.addItem(item);
            total += item.getSubtotal();
        }

        order.setSubtotalAmount(total);
        long discount = 0;
        if (form.getVoucherCode() != null && !form.getVoucherCode().isBlank()) {
            Voucher voucher = voucherService.validateAndGet(form.getVoucherCode(), total);
            discount = voucher.calculateDiscount(total);
            order.setVoucherCode(voucher.getCode());
            voucherService.markUsed(voucher);
        }
        order.setDiscountAmount(discount);
        order.setTotalAmount(Math.max(0, total - discount));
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

    public List<CustomerOrder> trackOrders(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String trimmed = query.trim();
        Optional<CustomerOrder> byCode = orderRepository.findByOrderCodeIgnoreCase(trimmed);
        if (byCode.isPresent()) {
            return List.of(byCode.get());
        }
        return orderRepository.findByCustomerPhoneOrderByCreatedAtDesc(trimmed);
    }

    @Transactional
    public CustomerOrder updateStatus(Long orderId, OrderStatus newStatus) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId));

        OrderStatus oldStatus = order.getStatus();
        if (oldStatus == newStatus) {
            return order;
        }

        // Restore stock if order is cancelled
        if (oldStatus != OrderStatus.CANCELLED && newStatus == OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {
                if (item.getProduct() != null) {
                    Product product = productRepository.findById(item.getProduct().getId()).orElse(null);
                    if (product != null) {
                        product.setStock(product.getStock() + item.getQuantity());
                        productRepository.save(product);
                    }
                }
            }
        }
        // Re-deduct stock if a cancelled order is reopened
        if (oldStatus == OrderStatus.CANCELLED && newStatus != OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {
                if (item.getProduct() != null) {
                    Product product = productRepository.findById(item.getProduct().getId()).orElse(null);
                    if (product != null) {
                        if (product.getStock() < item.getQuantity()) {
                            throw new IllegalStateException("Không đủ tồn kho để mở lại đơn cho sản phẩm: " + product.getName());
                        }
                        product.setStock(product.getStock() - item.getQuantity());
                        productRepository.save(product);
                    }
                }
            }
        }

        order.setStatus(newStatus);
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
