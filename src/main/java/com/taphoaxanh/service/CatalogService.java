package com.taphoaxanh.service;

import com.taphoaxanh.model.Category;
import com.taphoaxanh.model.Product;
import com.taphoaxanh.repository.CategoryRepository;
import com.taphoaxanh.repository.ProductRepository;
import com.taphoaxanh.util.AppUtils;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CatalogService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    public List<Category> findAllCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    public Optional<Category> findCategoryById(Long id) {
        return categoryRepository.findById(id);
    }

    public List<Product> findFeaturedProducts() {
        return productRepository.findByActiveTrueAndFeaturedTrueOrderByIdAsc();
    }

    public List<Product> searchStoreProducts(String keyword, Long categoryId, String sortKey) {
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        String normalized = AppUtils.toNormalizedSearch(cleanKeyword);
        return productRepository.searchActiveProducts(cleanKeyword, normalized, categoryId, resolveSort(sortKey));
    }

    public List<Product> searchAdminProducts(String keyword, Long categoryId) {
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        String normalized = AppUtils.toNormalizedSearch(cleanKeyword);
        return productRepository.searchAllProducts(cleanKeyword, normalized, categoryId, Sort.by(Sort.Direction.DESC, "id"));
    }

    public Optional<Product> findProductById(Long id) {
        return productRepository.findById(id);
    }

    public List<Product> findRelatedProducts(Product product) {
        if (product.getCategory() == null) {
            return List.of();
        }
        return productRepository.findByActiveTrueAndCategoryIdAndIdNot(product.getCategory().getId(), product.getId())
                .stream()
                .limit(4)
                .toList();
    }

    public List<Product> findLowStockProducts(int threshold) {
        return productRepository.findByActiveTrueAndStockLessThanEqualOrderByStockAsc(threshold);
    }

    @Transactional
    public Product saveProduct(Product formProduct, Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không hợp lệ"));

        Product target;
        if (formProduct.getId() != null) {
            target = productRepository.findById(formProduct.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm"));
        } else {
            target = new Product();
        }

        target.setName(formProduct.getName().trim());
        target.setNameNormalized(AppUtils.toNormalizedSearch(target.getName()));
        target.setPrice(formProduct.getPrice());
        target.setOriginalPrice(formProduct.getOriginalPrice() != null && formProduct.getOriginalPrice() > formProduct.getPrice()
                ? formProduct.getOriginalPrice() : null);
        target.setUnit(formProduct.getUnit().trim());
        target.setStock(Math.max(0, formProduct.getStock()));
        target.setDescription(formProduct.getDescription() != null ? formProduct.getDescription().trim() : "");
        target.setFeatured(formProduct.isFeatured());
        target.setActive(formProduct.isActive());
        target.setCategory(category);

        String imageUrl = formProduct.getImageUrl();
        if (imageUrl == null || imageUrl.isBlank()) {
            target.setImageUrl("/images/products/default-grocery.svg");
        } else {
            target.setImageUrl(imageUrl.trim());
        }

        if (target.getId() == null || target.getSlug() == null || target.getSlug().isBlank()) {
            target.setSlug(generateUniqueProductSlug(target.getName()));
        }

        return productRepository.save(target);
    }

    @Transactional
    public void deleteProduct(Long id) {
        productRepository.findById(id).ifPresent(product -> {
            // Soft-deactivate if referenced by order history, otherwise delete cleanly
            try {
                productRepository.delete(product);
                productRepository.flush();
            } catch (Exception ex) {
                product.setActive(false);
                productRepository.save(product);
            }
        });
    }

    @Transactional
    public Category saveCategory(Category formCategory) {
        Category target;
        if (formCategory.getId() != null) {
            target = categoryRepository.findById(formCategory.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy danh mục"));
        } else {
            target = new Category();
        }

        target.setName(formCategory.getName().trim());
        target.setIcon(formCategory.getIcon() != null && !formCategory.getIcon().isBlank() ? formCategory.getIcon().trim() : "🛒");
        target.setDescription(formCategory.getDescription() != null ? formCategory.getDescription().trim() : "");
        target.setDisplayOrder(formCategory.getDisplayOrder());

        if (target.getId() == null || target.getSlug() == null || target.getSlug().isBlank()) {
            target.setSlug(generateUniqueCategorySlug(target.getName()));
        }
        return categoryRepository.save(target);
    }

    @Transactional
    public void deleteCategory(Long id) {
        long productCount = productRepository.countByCategoryId(id);
        if (productCount > 0) {
            throw new IllegalStateException("Không thể xóa danh mục đang chứa " + productCount + " sản phẩm. Hãy chuyển sản phẩm sang danh mục khác trước.");
        }
        categoryRepository.deleteById(id);
    }

    private Sort resolveSort(String sortKey) {
        if (sortKey == null) {
            return Sort.by(Sort.Direction.DESC, "featured").and(Sort.by(Sort.Direction.ASC, "id"));
        }
        return switch (sortKey) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "name_asc" -> Sort.by(Sort.Direction.ASC, "name");
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt");
            default -> Sort.by(Sort.Direction.DESC, "featured").and(Sort.by(Sort.Direction.ASC, "id"));
        };
    }

    private String generateUniqueProductSlug(String name) {
        String base = AppUtils.slugify(name);
        String candidate = base;
        int counter = 1;
        while (productRepository.findBySlug(candidate).isPresent()) {
            candidate = base + "-" + (++counter);
        }
        return candidate;
    }

    private String generateUniqueCategorySlug(String name) {
        String base = AppUtils.slugify(name);
        String candidate = base;
        int counter = 1;
        while (categoryRepository.existsBySlug(candidate)) {
            candidate = base + "-" + (++counter);
        }
        return candidate;
    }
}
