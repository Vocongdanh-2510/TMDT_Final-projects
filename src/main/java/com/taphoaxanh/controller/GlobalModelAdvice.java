package com.taphoaxanh.controller;

import com.taphoaxanh.model.Category;
import com.taphoaxanh.model.Customer;
import com.taphoaxanh.repository.CustomerRepository;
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
    private final CustomerRepository customerRepository;

    public GlobalModelAdvice(CartService cartService,
                             CatalogService catalogService,
                             CustomerRepository customerRepository) {
        this.cartService = cartService;
        this.catalogService = catalogService;
        this.customerRepository = customerRepository;
    }

    @ModelAttribute("cartCount")
    public int cartCount(HttpSession session) {
        return cartService.getTotalQuantity(session);
    }

    @ModelAttribute("navCategories")
    public List<Category> navCategories() {
        return catalogService.findAllCategories();
    }

    @ModelAttribute("currentCustomer")
    public Customer currentCustomer(HttpSession session) {
        Object idObj = session.getAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY);
        if (idObj instanceof Long id) {
            return customerRepository.findById(id).orElse(null);
        }
        return null;
    }
}
