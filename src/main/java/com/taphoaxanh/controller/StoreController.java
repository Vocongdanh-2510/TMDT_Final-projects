package com.taphoaxanh.controller;

import com.taphoaxanh.dto.CartItem;
import com.taphoaxanh.dto.CheckoutForm;
import com.taphoaxanh.model.CustomerOrder;
import com.taphoaxanh.model.PaymentMethod;
import com.taphoaxanh.model.Product;
import com.taphoaxanh.service.CartService;
import com.taphoaxanh.service.CatalogService;
import com.taphoaxanh.service.OrderService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class StoreController {

    private final CatalogService catalogService;
    private final CartService cartService;
    private final OrderService orderService;

    public StoreController(CatalogService catalogService,
                           CartService cartService,
                           OrderService orderService) {
        this.catalogService = catalogService;
        this.cartService = cartService;
        this.orderService = orderService;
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
        model.addAttribute("product", product);
        model.addAttribute("relatedProducts", catalogService.findRelatedProducts(product));
        return "store/product-detail";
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
        if (!model.containsAttribute("checkoutForm")) {
            model.addAttribute("checkoutForm", new CheckoutForm());
        }
        model.addAttribute("cartItems", items);
        model.addAttribute("totalAmount", cartService.getTotalAmount(session));
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "store/checkout";
    }

    @PostMapping("/checkout")
    public String submitCheckout(@Valid @ModelAttribute("checkoutForm") CheckoutForm form,
                                 BindingResult bindingResult,
                                 HttpSession session,
                                 Model model,
                                 RedirectAttributes ra) {
        List<CartItem> items = cartService.getItems(session);
        if (items.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Giỏ hàng đang trống.");
            return "redirect:/cart";
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("cartItems", items);
            model.addAttribute("totalAmount", cartService.getTotalAmount(session));
            model.addAttribute("paymentMethods", PaymentMethod.values());
            return "store/checkout";
        }
        try {
            CustomerOrder order = orderService.placeOrder(form, session);
            return "redirect:/order-success/" + order.getOrderCode();
        } catch (IllegalStateException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("cartItems", items);
            model.addAttribute("totalAmount", cartService.getTotalAmount(session));
            model.addAttribute("paymentMethods", PaymentMethod.values());
            return "store/checkout";
        }
    }

    @GetMapping("/order-success/{orderCode}")
    public String orderSuccess(@PathVariable String orderCode, Model model, RedirectAttributes ra) {
        CustomerOrder order = orderService.findByOrderCode(orderCode).orElse(null);
        if (order == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng.");
            return "redirect:/";
        }
        model.addAttribute("order", order);
        return "store/order-success";
    }

    @GetMapping("/orders/track")
    public String trackOrders(@RequestParam(required = false) String query, Model model) {
        model.addAttribute("query", query != null ? query : "");
        if (query != null && !query.isBlank()) {
            model.addAttribute("orders", orderService.trackOrders(query));
            model.addAttribute("searched", true);
        } else {
            model.addAttribute("orders", List.of());
            model.addAttribute("searched", false);
        }
        return "store/order-track";
    }
}
