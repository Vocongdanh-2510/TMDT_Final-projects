package com.taphoaxanh.controller;

import com.taphoaxanh.dto.CartItem;
import com.taphoaxanh.service.CartService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartApiController {

    private final CartService cartService;

    public CartApiController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping("/add")
    public ResponseEntity<Map<String, Object>> addToCart(@RequestBody Map<String, Object> body,
                                                         HttpSession session) {
        try {
            Long productId = toLong(body.get("productId"));
            int quantity = body.get("quantity") != null ? toInt(body.get("quantity")) : 1;
            String message = cartService.addItem(session, productId, quantity);
            return ResponseEntity.ok(buildResponse(true, message, session));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(buildResponse(false, ex.getMessage(), session));
        }
    }

    @PostMapping("/update")
    public ResponseEntity<Map<String, Object>> updateCart(@RequestBody Map<String, Object> body,
                                                          HttpSession session) {
        try {
            Long productId = toLong(body.get("productId"));
            int quantity = toInt(body.get("quantity"));
            String message = cartService.updateQuantity(session, productId, quantity);
            return ResponseEntity.ok(buildResponse(true, message, session));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(buildResponse(false, ex.getMessage(), session));
        }
    }

    @PostMapping("/remove")
    public ResponseEntity<Map<String, Object>> removeFromCart(@RequestBody Map<String, Object> body,
                                                              HttpSession session) {
        Long productId = toLong(body.get("productId"));
        cartService.removeItem(session, productId);
        return ResponseEntity.ok(buildResponse(true, "Đã xóa sản phẩm khỏi giỏ hàng", session));
    }

    @PostMapping("/clear")
    public ResponseEntity<Map<String, Object>> clearCart(HttpSession session) {
        cartService.clearCart(session);
        return ResponseEntity.ok(buildResponse(true, "Đã làm trống giỏ hàng", session));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary(HttpSession session) {
        return ResponseEntity.ok(buildResponse(true, "OK", session));
    }

    private Map<String, Object> buildResponse(boolean success, String message, HttpSession session) {
        List<CartItem> items = cartService.getItems(session);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", success);
        res.put("message", message);
        res.put("cartCount", items.stream().mapToInt(CartItem::getQuantity).sum());
        res.put("totalAmount", items.stream().mapToLong(CartItem::getSubtotal).sum());
        res.put("items", items);
        return res;
    }

    private Long toLong(Object val) {
        if (val == null) {
            throw new IllegalArgumentException("Thiếu mã sản phẩm");
        }
        return Long.parseLong(val.toString());
    }

    private int toInt(Object val) {
        if (val == null) {
            return 1;
        }
        return Integer.parseInt(val.toString());
    }
}
