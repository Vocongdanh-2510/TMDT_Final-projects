package com.taphoaxanh.controller;

import com.taphoaxanh.dto.CartItem;
import com.taphoaxanh.dto.CartItemRequest;
import com.taphoaxanh.service.CartService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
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
    public ResponseEntity<Map<String, Object>> addToCart(@Valid @RequestBody CartItemRequest body,
                                                         HttpSession session) {
        try {
            int qty = body.getQuantity() != null && body.getQuantity() > 0 ? body.getQuantity() : 1;
            String message = cartService.addItem(session, body.getProductId(), qty);
            return ResponseEntity.ok(buildResponse(true, message, session));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(buildResponse(false, ex.getMessage(), session));
        }
    }

    @PostMapping("/update")
    public ResponseEntity<Map<String, Object>> updateCart(@Valid @RequestBody CartItemRequest body,
                                                          HttpSession session) {
        try {
            int qty = body.getQuantity() != null ? body.getQuantity() : 0;
            String message = cartService.updateQuantity(session, body.getProductId(), qty);
            return ResponseEntity.ok(buildResponse(true, message, session));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(buildResponse(false, ex.getMessage(), session));
        }
    }

    @PostMapping("/remove")
    public ResponseEntity<Map<String, Object>> removeFromCart(@Valid @RequestBody CartItemRequest body,
                                                              HttpSession session) {
        cartService.removeItem(session, body.getProductId());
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
}
