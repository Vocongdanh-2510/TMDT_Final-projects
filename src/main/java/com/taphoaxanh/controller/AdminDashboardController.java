package com.taphoaxanh.controller;

import com.taphoaxanh.model.CustomerOrder;
import com.taphoaxanh.model.OrderStatus;
import com.taphoaxanh.model.Product;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.ProductRepository;
import com.taphoaxanh.service.CatalogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private static final int LOW_STOCK_THRESHOLD = 10;

    private final CatalogService catalogService;
    private final ProductRepository productRepository;
    private final CustomerOrderRepository orderRepository;

    public AdminDashboardController(CatalogService catalogService,
                                    ProductRepository productRepository,
                                    CustomerOrderRepository orderRepository) {
        this.catalogService = catalogService;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        long completedRevenue = orderRepository.sumTotalAmountByStatus(OrderStatus.COMPLETED);
        long activeRevenue = orderRepository.sumTotalActiveRevenue();
        long pendingOrders = orderRepository.countByStatus(OrderStatus.PENDING);
        long shippingOrders = orderRepository.countByStatus(OrderStatus.SHIPPING);
        long completedOrders = orderRepository.countByStatus(OrderStatus.COMPLETED);
        long cancelledOrders = orderRepository.countByStatus(OrderStatus.CANCELLED);
        long totalOrders = orderRepository.count();
        long totalProducts = productRepository.count();
        long lowStockCount = productRepository.countByActiveTrueAndStockLessThanEqual(LOW_STOCK_THRESHOLD);

        List<Product> lowStockProducts = catalogService.findLowStockProducts(LOW_STOCK_THRESHOLD);
        List<CustomerOrder> recentOrders = orderRepository.findTop6ByOrderByCreatedAtDesc();

        // DB-side SQL aggregation per day (avoids loading entire orders table into memory)
        LocalDate today = LocalDate.now();
        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("dd/MM");
        List<String> chartLabels = new ArrayList<>();
        List<Long> chartRevenue = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            chartLabels.add(day.format(labelFmt));
            long dayTotal = orderRepository.sumActiveRevenueBetween(
                    day.atStartOfDay(),
                    day.plusDays(1).atStartOfDay()
            );
            chartRevenue.add(dayTotal);
        }

        model.addAttribute("activePage", "dashboard");
        model.addAttribute("completedRevenue", completedRevenue);
        model.addAttribute("activeRevenue", activeRevenue);
        model.addAttribute("pendingOrders", pendingOrders);
        model.addAttribute("shippingOrders", shippingOrders);
        model.addAttribute("completedOrders", completedOrders);
        model.addAttribute("cancelledOrders", cancelledOrders);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalProducts", totalProducts);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("lowStockProducts", lowStockProducts);
        model.addAttribute("recentOrders", recentOrders);
        model.addAttribute("chartLabels", chartLabels);
        model.addAttribute("chartRevenue", chartRevenue);
        return "admin/dashboard";
    }
}
