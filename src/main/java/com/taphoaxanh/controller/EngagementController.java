package com.taphoaxanh.controller;

import com.taphoaxanh.model.*;
import com.taphoaxanh.repository.BlogCommentRepository;
import com.taphoaxanh.repository.BlogPostRepository;
import com.taphoaxanh.repository.CustomerRepository;
import com.taphoaxanh.repository.SupportTicketRepository;
import com.taphoaxanh.service.CatalogService;
import com.taphoaxanh.service.RateLimiterService;
import com.taphoaxanh.service.VoucherService;
import com.taphoaxanh.service.XuService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
public class EngagementController {

    private final XuService xuService;
    private final VoucherService voucherService;
    private final CatalogService catalogService;
    private final CustomerRepository customerRepository;
    private final BlogPostRepository blogPostRepository;
    private final BlogCommentRepository blogCommentRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final RateLimiterService rateLimiterService;

    public EngagementController(XuService xuService,
                                VoucherService voucherService,
                                CatalogService catalogService,
                                CustomerRepository customerRepository,
                                BlogPostRepository blogPostRepository,
                                BlogCommentRepository blogCommentRepository,
                                SupportTicketRepository supportTicketRepository,
                                RateLimiterService rateLimiterService) {
        this.xuService = xuService;
        this.voucherService = voucherService;
        this.catalogService = catalogService;
        this.customerRepository = customerRepository;
        this.blogPostRepository = blogPostRepository;
        this.blogCommentRepository = blogCommentRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.rateLimiterService = rateLimiterService;
    }

    // ==================== TẠP HÓA XU & DAILY CHECK-IN ====================

    @GetMapping("/xu")
    public String xuDashboard(HttpSession session, Model model) {
        Customer customer = getLoggedInCustomer(session);
        if (customer == null) {
            return "redirect:/login?next=/xu";
        }
        model.addAttribute("customer", customer);
        model.addAttribute("todayReward", xuService.getRewardForDay(LocalDate.now().getDayOfWeek()));
        model.addAttribute("todayDayOfWeek", LocalDate.now().getDayOfWeek().getValue());
        model.addAttribute("transactions", xuService.getHistory(customer.getId()));
        return "store/xu";
    }

    @PostMapping("/xu/checkin")
    public String doCheckIn(HttpSession session, RedirectAttributes ra) {
        Customer customer = getLoggedInCustomer(session);
        if (customer == null) {
            return "redirect:/login?next=/xu";
        }
        try {
            long reward = xuService.dailyCheckIn(customer.getId());
            ra.addFlashAttribute("successMessage",
                    "🎉 Điểm danh thành công! Bạn vừa nhận +" + reward + " Tạp Hóa Xu (1 Xu = 1₫).");
        } catch (IllegalStateException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/xu";
    }

    // ==================== KHO VOUCHER & FLASH SALE ====================

    @GetMapping("/vouchers")
    public String voucherWallet(Model model) {
        model.addAttribute("vouchers", voucherService.findActiveVouchers());
        return "store/vouchers";
    }

    @GetMapping("/flash-sale")
    public String flashSale(Model model) {
        List<Product> deals = catalogService.searchStoreProducts("", null, "featured").stream()
                .filter(p -> p.getDiscountPercent() > 0)
                .toList();
        model.addAttribute("deals", deals);
        return "store/flash-sale";
    }

    // ==================== BLOG & CONTENT MARKETING ====================

    @GetMapping("/blog")
    public String blogList(@RequestParam(required = false) String category, Model model) {
        List<BlogPost> posts = (category != null && !category.isBlank())
                ? blogPostRepository.findByCategoryIgnoreCaseOrderByPublishedAtDesc(category.trim())
                : blogPostRepository.findAllByOrderByPublishedAtDesc();
        model.addAttribute("posts", posts);
        model.addAttribute("selectedCategory", category != null ? category : "");
        return "store/blog";
    }

    @GetMapping("/blog/{slug}")
    public String blogDetail(@PathVariable String slug, Model model, RedirectAttributes ra) {
        BlogPost post = blogPostRepository.findBySlug(slug).orElse(null);
        if (post == null) {
            ra.addFlashAttribute("errorMessage", "Bài viết không tồn tại.");
            return "redirect:/blog";
        }
        post.setViewCount(post.getViewCount() + 1);
        blogPostRepository.save(post);

        model.addAttribute("post", post);
        model.addAttribute("comments", blogCommentRepository.findByPostIdOrderByCreatedAtDesc(post.getId()));
        return "store/blog-detail";
    }

    @PostMapping("/blog/{slug}/comment")
    public String addBlogComment(@PathVariable String slug,
                                 @RequestParam String content,
                                 HttpSession session,
                                 RedirectAttributes ra) {
        Customer customer = getLoggedInCustomer(session);
        if (customer == null || !customer.isProfileComplete()) {
            ra.addFlashAttribute("infoMessage", "Vui lòng đăng nhập bằng SĐT để bình luận bài viết.");
            return "redirect:/login?next=/blog/" + slug;
        }
        BlogPost post = blogPostRepository.findBySlug(slug).orElse(null);
        if (post == null) {
            return "redirect:/blog";
        }
        if (content == null || content.isBlank()) {
            ra.addFlashAttribute("errorMessage", "Nội dung bình luận không được để trống.");
            return "redirect:/blog/" + slug;
        }
        blogCommentRepository.save(new BlogComment(post, customer.getFullName(), content.trim()));
        ra.addFlashAttribute("successMessage", "Đã đăng bình luận của bạn!");
        return "redirect:/blog/" + slug;
    }

    // ==================== LIÊN HỆ & PHẢN HỒI KHIẾU NẠI ====================

    @GetMapping("/contact")
    public String contactPage(HttpSession session, Model model) {
        SupportTicket ticket = new SupportTicket();
        Customer customer = getLoggedInCustomer(session);
        if (customer != null) {
            ticket.setFullName(customer.getFullName());
            ticket.setPhone(customer.getPhone());
        }
        model.addAttribute("ticket", ticket);
        return "store/contact";
    }

    @PostMapping("/contact")
    public String submitContact(@Valid @ModelAttribute("ticket") SupportTicket ticket,
                                BindingResult bindingResult,
                                HttpServletRequest request,
                                RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            return "store/contact";
        }
        String ip = request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
        if (!rateLimiterService.allowRequest("contact:" + ip, 5, 300)) {
            ra.addFlashAttribute("errorMessage", "Bạn đã gửi quá nhiều yêu cầu liên hệ. Vui lòng thử lại sau ít phút.");
            return "redirect:/contact";
        }
        ticket.setStatus("OPEN");
        supportTicketRepository.save(ticket);
        ra.addFlashAttribute("successMessage",
                "Cảm ơn bạn đã gửi phản hồi! Đội ngũ CSKH Tạp Hóa Xanh đã tiếp nhận và sẽ liên hệ lại sớm nhất.");
        return "redirect:/contact";
    }

    private Customer getLoggedInCustomer(HttpSession session) {
        if (session == null) return null;
        Object idObj = session.getAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY);
        if (idObj instanceof Long id) {
            return customerRepository.findById(id).orElse(null);
        }
        return null;
    }
}
