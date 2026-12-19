package com.taphoaxanh.controller;

import com.taphoaxanh.model.Product;
import com.taphoaxanh.repository.ProductRepository;
import com.taphoaxanh.service.CatalogService;
import com.taphoaxanh.service.FileUploadService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/products")
public class AdminProductController {

    private final CatalogService catalogService;
    private final ProductRepository productRepository;
    private final FileUploadService fileUploadService;

    public AdminProductController(CatalogService catalogService,
                                  ProductRepository productRepository,
                                  FileUploadService fileUploadService) {
        this.catalogService = catalogService;
        this.productRepository = productRepository;
        this.fileUploadService = fileUploadService;
    }

    @GetMapping
    public String listProducts(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) Long categoryId,
                               Model model) {
        model.addAttribute("activePage", "products");
        model.addAttribute("products", catalogService.searchAdminProducts(keyword, categoryId));
        model.addAttribute("categories", catalogService.findAllCategories());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("selectedCategoryId", categoryId);
        return "admin/products";
    }

    @GetMapping("/new")
    public String newProductForm(Model model) {
        Product product = new Product();
        product.setActive(true);
        product.setStock(20);
        product.setUnit("gói");
        model.addAttribute("activePage", "products");
        model.addAttribute("product", product);
        model.addAttribute("categories", catalogService.findAllCategories());
        model.addAttribute("isEdit", false);
        return "admin/product-form";
    }

    @GetMapping("/{id}/edit")
    public String editProductForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Product product = catalogService.findProductById(id).orElse(null);
        if (product == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm.");
            return "redirect:/admin/products";
        }
        model.addAttribute("activePage", "products");
        model.addAttribute("product", product);
        model.addAttribute("categories", catalogService.findAllCategories());
        model.addAttribute("isEdit", true);
        return "admin/product-form";
    }

    @PostMapping("/save")
    public String saveProduct(@Valid @ModelAttribute Product product,
                              BindingResult bindingResult,
                              @RequestParam Long categoryId,
                              @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                              RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            String err = bindingResult.getFieldErrors().stream()
                    .findFirst().map(e -> e.getDefaultMessage()).orElse("Dữ liệu sản phẩm không hợp lệ.");
            ra.addFlashAttribute("errorMessage", err);
            return "redirect:/admin/products";
        }
        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                String uploadedUrl = fileUploadService.storeRasterImage(imageFile);
                product.setImageUrl(uploadedUrl);
            }
            catalogService.saveProduct(product, categoryId);
            ra.addFlashAttribute("successMessage",
                    product.getId() == null ? "Đã thêm sản phẩm mới thành công!" : "Đã cập nhật sản phẩm thành công!");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Lỗi: " + ex.getMessage());
        }
        return "redirect:/admin/products";
    }

    @PostMapping("/{id}/stock")
    public String quickUpdateStock(@PathVariable Long id,
                                   @RequestParam int stock,
                                   RedirectAttributes ra) {
        productRepository.findById(id).ifPresentOrElse(p -> {
            p.setStock(Math.max(0, stock));
            productRepository.save(p);
            ra.addFlashAttribute("successMessage",
                    "Đã cập nhật tồn kho \"" + p.getName() + "\" thành " + p.getStock() + " " + p.getUnit());
        }, () -> ra.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm."));
        return "redirect:/admin/products";
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleProductActive(@PathVariable Long id, RedirectAttributes ra) {
        productRepository.findById(id).ifPresentOrElse(p -> {
            p.setActive(!p.isActive());
            productRepository.save(p);
            ra.addFlashAttribute("successMessage",
                    "Đã chuyển \"" + p.getName() + "\" sang trạng thái: " + (p.isActive() ? "Đang bán" : "Đang ẩn"));
        }, () -> ra.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm."));
        return "redirect:/admin/products";
    }

    @PostMapping("/{id}/delete")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes ra) {
        catalogService.deleteProduct(id);
        ra.addFlashAttribute("successMessage", "Đã xóa (hoặc ẩn) sản phẩm thành công.");
        return "redirect:/admin/products";
    }
}
