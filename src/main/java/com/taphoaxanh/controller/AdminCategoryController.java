package com.taphoaxanh.controller;

import com.taphoaxanh.model.Category;
import com.taphoaxanh.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/categories")
public class AdminCategoryController {

    private final CatalogService catalogService;

    public AdminCategoryController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public String listCategories(@RequestParam(required = false) Long editId, Model model) {
        model.addAttribute("activePage", "categories");
        model.addAttribute("categories", catalogService.findAllCategories());
        Category formCategory = editId != null
                ? catalogService.findCategoryById(editId).orElse(new Category())
                : new Category();
        model.addAttribute("categoryForm", formCategory);
        return "admin/categories";
    }

    @PostMapping("/save")
    public String saveCategory(@Valid @ModelAttribute Category category,
                               BindingResult bindingResult,
                               RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            ra.addFlashAttribute("errorMessage", "Tên danh mục không được để trống.");
            return "redirect:/admin/categories";
        }
        try {
            catalogService.saveCategory(category);
            ra.addFlashAttribute("successMessage",
                    category.getId() == null ? "Đã thêm danh mục mới!" : "Đã cập nhật danh mục!");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Lỗi: " + ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes ra) {
        try {
            catalogService.deleteCategory(id);
            ra.addFlashAttribute("successMessage", "Đã xóa danh mục thành công.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/categories";
    }
}
