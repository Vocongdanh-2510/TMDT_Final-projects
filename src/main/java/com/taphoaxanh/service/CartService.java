package com.taphoaxanh.service;

import com.taphoaxanh.dto.CartItem;
import com.taphoaxanh.model.Product;
import com.taphoaxanh.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CartService {

    private static final String CART_SESSION_KEY = "TAPHOA_SHOPPING_CART";

    private final ProductRepository productRepository;

    public CartService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Integer> getCartMap(HttpSession session) {
        Object attr = session.getAttribute(CART_SESSION_KEY);
        if (attr instanceof Map<?, ?>) {
            return (Map<Long, Integer>) attr;
        }
        Map<Long, Integer> cart = new LinkedHashMap<>();
        session.setAttribute(CART_SESSION_KEY, cart);
        return cart;
    }

    public String addItem(HttpSession session, Long productId, int quantity) {
        if (quantity <= 0) {
            quantity = 1;
        }
        Product product = productRepository.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại hoặc đã ngừng bán"));

        if (product.getStock() <= 0) {
            throw new IllegalArgumentException("Sản phẩm \"" + product.getName() + "\" hiện đã hết hàng");
        }

        Map<Long, Integer> cart = getCartMap(session);
        int currentQty = cart.getOrDefault(productId, 0);
        int newQty = currentQty + quantity;
        if (newQty > product.getStock()) {
            newQty = product.getStock();
            cart.put(productId, newQty);
            return "Đã cập nhật tối đa " + newQty + " " + product.getUnit() + " theo số lượng tồn kho";
        }
        cart.put(productId, newQty);
        return "Đã thêm \"" + product.getName() + "\" vào giỏ hàng";
    }

    public String updateQuantity(HttpSession session, Long productId, int quantity) {
        Map<Long, Integer> cart = getCartMap(session);
        if (quantity <= 0) {
            cart.remove(productId);
            return "Đã xóa sản phẩm khỏi giỏ hàng";
        }
        Product product = productRepository.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại"));

        if (product.getStock() <= 0) {
            cart.remove(productId);
            throw new IllegalArgumentException("Sản phẩm hiện đã hết hàng");
        }

        int clamped = Math.min(quantity, product.getStock());
        cart.put(productId, clamped);
        if (clamped < quantity) {
            return "Chỉ còn " + clamped + " " + product.getUnit() + " trong kho";
        }
        return "Đã cập nhật số lượng";
    }

    public void removeItem(HttpSession session, Long productId) {
        getCartMap(session).remove(productId);
    }

    public void clearCart(HttpSession session) {
        getCartMap(session).clear();
    }

    public List<CartItem> getItems(HttpSession session) {
        Map<Long, Integer> cart = getCartMap(session);
        if (cart.isEmpty()) {
            return List.of();
        }
        // Single batch query to eliminate N+1 selects
        Map<Long, Product> productMap = new LinkedHashMap<>();
        for (Product p : productRepository.findAllById(cart.keySet())) {
            productMap.put(p.getId(), p);
        }

        List<CartItem> items = new ArrayList<>();
        List<Long> invalidIds = new ArrayList<>();

        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Product product = productMap.get(entry.getKey());
            if (product == null || !product.isActive() || product.getStock() <= 0) {
                invalidIds.add(entry.getKey());
                continue;
            }
            int qty = Math.min(entry.getValue(), product.getStock());
            if (qty != entry.getValue()) {
                entry.setValue(qty);
            }
            items.add(new CartItem(
                    product.getId(),
                    product.getName(),
                    product.getUnit(),
                    product.getImageUrl(),
                    product.getPrice(),
                    qty,
                    product.getStock()
            ));
        }
        invalidIds.forEach(cart::remove);
        return items;
    }

    public int getTotalQuantity(HttpSession session) {
        return getItems(session).stream().mapToInt(CartItem::getQuantity).sum();
    }

    public long getTotalAmount(HttpSession session) {
        return getItems(session).stream().mapToLong(CartItem::getSubtotal).sum();
    }
}
