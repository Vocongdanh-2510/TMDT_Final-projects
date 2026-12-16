package com.taphoaxanh.controller;

import com.taphoaxanh.model.Category;
import com.taphoaxanh.service.CartService;
import com.taphoaxanh.service.CatalogService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class GlobalModelAdvice {

    private final CartService cartService;
    private final CatalogService catalogService;

    public GlobalModelAdvice(CartService cartService, CatalogService catalogService) {
        this.cartService = cartService;
        this.catalogService = catalogService;
    }

    @ModelAttribute("cartCount")
    public int cartCount(HttpSession session) {
        return cartService.getTotalQuantity(session);
    }

    @ModelAttribute("navCategories")
    public List<Category> navCategories() {
        return catalogService.findAllCategories();
    }
}
