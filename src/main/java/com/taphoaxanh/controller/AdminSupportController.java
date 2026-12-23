package com.taphoaxanh.controller;

import com.taphoaxanh.repository.SupportTicketRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/support")
public class AdminSupportController {

    private final SupportTicketRepository ticketRepository;

    public AdminSupportController(SupportTicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @GetMapping
    public String listTickets(Model model) {
        model.addAttribute("activePage", "support");
        model.addAttribute("tickets", ticketRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("openCount", ticketRepository.countByStatus("OPEN"));
        return "admin/support";
    }

    @PostMapping("/{id}/reply")
    public String replyTicket(@PathVariable Long id,
                              @RequestParam String adminReply,
                              RedirectAttributes ra) {
        ticketRepository.findById(id).ifPresentOrElse(ticket -> {
            ticket.setAdminReply(adminReply != null ? adminReply.trim() : "");
            ticket.setStatus("RESOLVED");
            ticketRepository.save(ticket);
            ra.addFlashAttribute("successMessage", "Đã phản hồi và đánh dấu hoàn tất yêu cầu #" + id);
        }, () -> ra.addFlashAttribute("errorMessage", "Không tìm thấy yêu cầu hỗ trợ."));
        return "redirect:/admin/support";
    }
}
