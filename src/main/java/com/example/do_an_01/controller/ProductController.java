package com.example.do_an_01.controller;

import com.example.do_an_01.entity.Category;
import com.example.do_an_01.entity.Product;
import com.example.do_an_01.entity.User;
import com.example.do_an_01.service.CategoryService;
import com.example.do_an_01.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class ProductController {
    
    @Autowired
    private ProductService productService;
    
    @Autowired
    private CategoryService categoryService;
    
    // Web MVC endpoint for products page
    @GetMapping("/products")
    public String listProducts(
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            HttpSession session,
            Model model
    ) {
        // Lấy user từ session
        User user = (User) session.getAttribute("user");
        if (user != null) {
            model.addAttribute("user", user);
        }
        
        // Lấy tất cả categories cho filter sidebar
        List<Category> categories = categoryService.getAllCategories();
        model.addAttribute("categories", categories);
        
        // Parse sortBy parameter (can be "name", "price", or "price,desc")
        String sortField = sortBy;
        String sortDirection = "asc";
        
        if (sortBy.contains(",")) {
            String[] parts = sortBy.split(",");
            sortField = parts[0];
            sortDirection = parts.length > 1 ? parts[1] : "asc";
        }
        
        // Tạo Sort object
        Sort sort = sortDirection.equalsIgnoreCase("desc") 
                ? Sort.by(sortField).descending() 
                : Sort.by(sortField).ascending();
        
        // Tạo Pageable object
        Pageable pageable = PageRequest.of(page, size, sort);
        
        // Lấy products theo filter
        Page<Product> productPage;
        
        // Check if search keyword is provided
        if (search != null && !search.trim().isEmpty()) {
            if (categoryId != null) {
                // Search within category
                productPage = productService.searchProductsByCategory(categoryId, search.trim(), pageable);
            } else {
                // Search all products
                productPage = productService.searchProducts(search.trim(), pageable);
            }
        } else if (categoryId != null && minPrice != null && maxPrice != null) {
            // Filter by category and price range
            productPage = productService.findByCategoryAndPriceRange(categoryId, minPrice, maxPrice, pageable);
        } else if (categoryId != null) {
            // Filter by category only
            productPage = productService.findByCategory(categoryId, pageable);
        } else if (minPrice != null && maxPrice != null) {
            // Filter by price range only
            productPage = productService.findByPriceRange(minPrice, maxPrice, pageable);
        } else {
            // No filter
            productPage = productService.findAllProducts(pageable);
        }
        
        // Add data to model
        model.addAttribute("products", productPage);
        
        // Add filter params to model for maintaining state
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("searchKeyword", search);
        model.addAttribute("sortBy", sortBy);
        
        // Add selected category name for display
        if (categoryId != null) {
            categoryService.getCategoryById(categoryId).ifPresent(category -> {
                model.addAttribute("selectedCategoryName", category.getName());
            });
        }
        
        return "products";
    }
    
    // Web MVC endpoint for product detail page
    @GetMapping("/products/{id}")
    public String productDetail(
            @PathVariable Integer id,
            HttpSession session,
            Model model
    ) {
        // Lấy user từ session
        User user = (User) session.getAttribute("user");
        if (user != null) {
            model.addAttribute("user", user);
        }
        
        // Lấy product theo id
        Product product = productService.getProductById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
        
        // Tăng view count
        if (product.getView() == null) {
            product.setView(1);
        } else {
            product.setView(product.getView() + 1);
        }
        productService.updateProduct(id, product);
        
        // Lấy related products (cùng category, loại trừ product hiện tại, lấy tối đa 4 sản phẩm)
        List<Product> relatedProducts = null;
        if (product.getCategory() != null) {
            relatedProducts = productService.findRelatedProducts(product.getCategory().getId(), id, 4);
        }
        
        model.addAttribute("product", product);
        model.addAttribute("relatedProducts", relatedProducts);
        
        return "product-detail";
    }
    
    // REST API endpoints
    @RestController
    @RequestMapping("/api/products")
    @CrossOrigin(origins = "*")
    public static class ProductApiController {
        
        @Autowired
        private ProductService productService;
    
        @GetMapping
        public ResponseEntity<List<Product>> getAllProducts() {
            List<Product> products = productService.getAllProducts();
            return ResponseEntity.ok(products);
        }
        
        @GetMapping("/{id}")
        public ResponseEntity<Product> getProductById(@PathVariable Integer id) {
            return productService.getProductById(id)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        
        @GetMapping("/category/{categoryId}")
        public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable Integer categoryId) {
            List<Product> products = productService.getProductsByCategory(categoryId);
            return ResponseEntity.ok(products);
        }
        
        @PostMapping
        public ResponseEntity<Product> createProduct(@RequestBody Product product) {
            Product createdProduct = productService.createProduct(product);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdProduct);
        }
        
        @PutMapping("/{id}")
        public ResponseEntity<Product> updateProduct(@PathVariable Integer id, @RequestBody Product product) {
            try {
                Product updatedProduct = productService.updateProduct(id, product);
                return ResponseEntity.ok(updatedProduct);
            } catch (RuntimeException e) {
                return ResponseEntity.notFound().build();
            }
        }
        
        @DeleteMapping("/{id}")
        public ResponseEntity<Void> deleteProduct(@PathVariable Integer id) {
            productService.deleteProduct(id);
            return ResponseEntity.noContent().build();
        }
        
        @GetMapping("/search")
        public ResponseEntity<List<Product>> searchProducts(@RequestParam String keyword) {
            List<Product> products = productService.getAllProducts()
                    .stream()
                    .filter(p -> p.getName() != null && 
                            p.getName().toLowerCase().contains(keyword.toLowerCase()))
                    .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(products);
        }
    }
}