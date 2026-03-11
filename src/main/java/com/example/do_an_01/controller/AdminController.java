package com.example.do_an_01.controller;

import com.example.do_an_01.entity.*;
import com.example.do_an_01.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.do_an_01.repository.OrderItemRepository;
import com.example.do_an_01.repository.OrderRepository;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private ProductService productService;
    
    @Autowired
    private CategoryService categoryService;
    
    @Autowired
    private OrderService orderService;
    
    @Autowired
    private ProductImageService productImageService;
    
    @Autowired
    private OrderItemRepository orderItemRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    // Check admin access
    private boolean checkAdminAccess(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user != null && "ADMIN".equalsIgnoreCase(user.getRole());
    }
    
    // Admin Dashboard
    @GetMapping("/dashboard")
    public String adminDashboard(HttpSession session, Model model) {
        if (!checkAdminAccess(session)) {
            return "redirect:/login";
        }
        
        User admin = (User) session.getAttribute("user");
        model.addAttribute("admin", admin);
        
        // Statistics
        long totalUsers = userService.getAllUsers().size();
        long totalProducts = productService.getAllProducts().size();
        long totalCategories = categoryService.getAllCategories().size();
        List<Order> allOrders = orderService.getAllOrders();
        long totalOrders = allOrders.size();
        
        // Calculate total revenue
        double totalRevenue = allOrders.stream()
                .mapToDouble(Order::getTotalPrice)
                .sum();
        
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalProducts", totalProducts);
        model.addAttribute("totalCategories", totalCategories);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalRevenue", totalRevenue);
        
        // Recent orders (last 5)
        List<Order> recentOrders = allOrders.stream()
                .sorted((o1, o2) -> o2.getCreatedAt().compareTo(o1.getCreatedAt()))
                .limit(5)
                .toList();
        model.addAttribute("recentOrders", recentOrders);
        
        // ========== CHART DATA ==========
        
        // 1. Monthly Revenue & Orders (last 6 months)
        List<String> monthLabels = new ArrayList<>();
        List<Double> monthlyRevenue = new ArrayList<>();
        List<Long> monthlyOrders = new ArrayList<>();
        
        YearMonth currentMonth = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth month = currentMonth.minusMonths(i);
            monthLabels.add(month.format(DateTimeFormatter.ofPattern("MMM yyyy")));
            
            LocalDateTime startOfMonth = month.atDay(1).atStartOfDay();
            LocalDateTime endOfMonth = month.atEndOfMonth().atTime(23, 59, 59);
            
            double revenue = allOrders.stream()
                    .filter(o -> o.getCreatedAt() != null 
                            && !o.getCreatedAt().isBefore(startOfMonth) 
                            && !o.getCreatedAt().isAfter(endOfMonth))
                    .mapToDouble(Order::getTotalPrice)
                    .sum();
            
            long orderCount = allOrders.stream()
                    .filter(o -> o.getCreatedAt() != null 
                            && !o.getCreatedAt().isBefore(startOfMonth) 
                            && !o.getCreatedAt().isAfter(endOfMonth))
                    .count();
            
            monthlyRevenue.add(revenue);
            monthlyOrders.add(orderCount);
        }
        
        model.addAttribute("monthLabels", monthLabels);
        model.addAttribute("monthlyRevenue", monthlyRevenue);
        model.addAttribute("monthlyOrders", monthlyOrders);
        
        // 2. Order Status Distribution
        Map<String, Long> orderStatusMap = new LinkedHashMap<>();
        String[] statuses = {"Processing", "Shipped", "Delivered", "Cancelled"};
        for (String s : statuses) {
            long count = allOrders.stream()
                    .filter(o -> s.equalsIgnoreCase(o.getStatus()))
                    .count();
            if (count > 0) {
                orderStatusMap.put(s, count);
            }
        }
        // Include other statuses not in the predefined list
        allOrders.stream()
                .filter(o -> o.getStatus() != null)
                .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()))
                .forEach((status, count) -> {
                    boolean exists = false;
                    for (String s : statuses) {
                        if (s.equalsIgnoreCase(status)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        orderStatusMap.put(status, count);
                    }
                });
        
        model.addAttribute("orderStatusLabels", new ArrayList<>(orderStatusMap.keySet()));
        model.addAttribute("orderStatusData", new ArrayList<>(orderStatusMap.values()));
        
        // 3. Products by Category
        List<Category> categories = categoryService.getAllCategories();
        List<String> categoryLabels = new ArrayList<>();
        List<Long> categoryProductCounts = new ArrayList<>();
        
        for (Category cat : categories) {
            categoryLabels.add(cat.getName());
            long productCount = productService.getProductsByCategory(cat.getId()).size();
            categoryProductCounts.add(productCount);
        }
        
        model.addAttribute("categoryLabels", categoryLabels);
        model.addAttribute("categoryProductCounts", categoryProductCounts);
        
        // 4. Top Selling Products (top 5)
        List<Object[]> topSellingRaw = orderItemRepository.findTopSellingProducts();
        List<String> topProductLabels = new ArrayList<>();
        List<Long> topProductQuantities = new ArrayList<>();
        
        int limit = Math.min(5, topSellingRaw.size());
        for (int i = 0; i < limit; i++) {
            Object[] row = topSellingRaw.get(i);
            topProductLabels.add((String) row[0]);
            topProductQuantities.add((Long) row[1]);
        }
        
        model.addAttribute("topProductLabels", topProductLabels);
        model.addAttribute("topProductQuantities", topProductQuantities);
        
        return "admin/dashboard";
    }
    
    // ============= PRODUCTS MANAGEMENT =============
    @GetMapping("/products")
    public String manageProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            HttpSession session,
            Model model
    ) {
        if (!checkAdminAccess(session)) {
            return "redirect:/login";
        }
        
        User admin = (User) session.getAttribute("user");
        model.addAttribute("admin", admin);
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<Product> productPage;
        
        if (search != null && !search.isEmpty()) {
            productPage = productService.searchProducts(search, pageable);
            model.addAttribute("search", search);
        } else {
            productPage = productService.getAllProductsPaged(pageable);
        }
        
        model.addAttribute("products", productPage);
        
        return "admin/products";
    }
    
    @GetMapping("/products/add")
    public String showAddProductForm(HttpSession session, Model model) {
        if (!checkAdminAccess(session)) {
            return "redirect:/login";
        }
        
        User admin = (User) session.getAttribute("user");
        model.addAttribute("admin", admin);
        model.addAttribute("product", new Product());
        model.addAttribute("categories", categoryService.getAllCategories());
        
        return "admin/product-form";
    }
    
    @GetMapping("/products/edit/{id}")
    public String showEditProductForm(@PathVariable Integer id, HttpSession session, Model model) {
        if (!checkAdminAccess(session)) {
            return "redirect:/login";
        }
        
        User admin = (User) session.getAttribute("user");
        model.addAttribute("admin", admin);
        
        Product product = productService.getProductById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        model.addAttribute("product", product);
        model.addAttribute("categories", categoryService.getAllCategories());
        
        return "admin/product-form";
    }
    
    // ===== AJAX API: Upload single image (gallery) =====
    @PostMapping("/api/upload-image")
    @ResponseBody
    public Map<String, Object> uploadSingleImage(@RequestParam("file") MultipartFile file) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (file.isEmpty()) {
                response.put("success", false);
                response.put("message", "File is empty");
                return response;
            }
            String filename = saveImage(file);
            response.put("success", true);
            response.put("filename", filename);
            response.put("message", "Upload successful");
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Upload failed: " + e.getMessage());
        }
        return response;
    }
    
    @PostMapping("/products/save")
    public String saveProduct(@ModelAttribute Product product, 
                            @RequestParam(value = "mainImagePath", required = false) String mainImagePath,
                            @RequestParam(value = "galleryImagePaths", required = false) String galleryImagePaths,
                            @RequestParam(value = "categoryId", required = false) Integer categoryId,
                            RedirectAttributes redirectAttributes) {
        try {
            System.out.println("=== Saving Product ===");
            System.out.println("Product ID: " + product.getId());
            System.out.println("Category ID: " + categoryId);
            System.out.println("Main image path: " + mainImagePath);
            System.out.println("Gallery image paths: " + galleryImagePaths);
            
            // Set category from ID
            if (categoryId != null) {
                Category category = categoryService.getCategoryById(categoryId)
                    .orElseThrow(() -> new RuntimeException("Category not found with id: " + categoryId));
                product.setCategory(category);
            }
            
            // Handle main image - already uploaded via AJAX, path stored in hidden input
            if (mainImagePath != null && !mainImagePath.trim().isEmpty()) {
                product.setImageUrl(mainImagePath.trim());
            } else if (product.getId() == null) {
                throw new RuntimeException("Main image is required for new products");
            }
            
            // Gallery images: already uploaded via AJAX, just save the paths
            if (galleryImagePaths != null && !galleryImagePaths.trim().isEmpty()) {
                product.setGalleryImages(galleryImagePaths.trim());
                System.out.println("Gallery images set: " + galleryImagePaths);
            } else {
                product.setGalleryImages(null);
            }
            
            if (product.getId() == null) {
                productService.createProduct(product);
                redirectAttributes.addFlashAttribute("successMessage", "Product created successfully!");
            } else {
                productService.updateProduct(product.getId(), product);
                redirectAttributes.addFlashAttribute("successMessage", "Product updated successfully!");
            }
        } catch (Exception e) {
            System.err.println("Error saving product: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Error saving product: " + e.getMessage());
        }
        return "redirect:/admin/products";
    }
    
    private String saveImage(MultipartFile file) throws IOException {
        String uploadDir = "uploads/products/";
        File directory = new File(uploadDir);
        if (!directory.exists()) {
            directory.mkdirs();
        }
        
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String filename = System.currentTimeMillis() + "_" + UUID.randomUUID().toString() + extension;
        
        Path filePath = Paths.get(uploadDir + filename);
        Files.write(filePath, file.getBytes());
        
        // Lưu với path đầy đủ để dễ hiển thị
        return "uploads/products/" + filename;
    }
    
    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            productService.deleteProduct(id);
            redirectAttributes.addFlashAttribute("successMessage", "Product deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting product: " + e.getMessage());
        }
        return "redirect:/admin/products";
    }
    
    // ============= CATEGORIES MANAGEMENT =============
    @GetMapping("/categories")
    public String manageCategories(HttpSession session, Model model) {
        if (!checkAdminAccess(session)) {
            return "redirect:/login";
        }
        
        User admin = (User) session.getAttribute("user");
        model.addAttribute("admin", admin);
        model.addAttribute("categories", categoryService.getAllCategories());
        
        return "admin/categories";
    }
    
    @PostMapping("/categories/save")
    public String saveCategory(@RequestParam(required = false) Integer id,
                               @RequestParam String name,
                               @RequestParam(required = false) String description,
                               @RequestParam(required = false) MultipartFile thumbnailFile,
                               RedirectAttributes redirectAttributes) {
        try {
            Category category;
            if (id == null) {
                category = new Category();
            } else {
                category = categoryService.getCategoryById(id)
                        .orElseThrow(() -> new RuntimeException("Category not found"));
            }
            category.setName(name);
            category.setDescription(description);

            if (thumbnailFile != null && !thumbnailFile.isEmpty()) {
                String uploadDir = "uploads/categories/";
                Path uploadPath = Paths.get(uploadDir);
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
                String originalFilename = thumbnailFile.getOriginalFilename();
                String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
                String filename = System.currentTimeMillis() + "_" + UUID.randomUUID() + extension;
                Files.copy(thumbnailFile.getInputStream(), uploadPath.resolve(filename),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                category.setThumbnail("/uploads/categories/" + filename);
            }

            if (id == null) {
                categoryService.createCategory(category);
                redirectAttributes.addFlashAttribute("successMessage", "Category created successfully!");
            } else {
                categoryService.updateCategory(id, category);
                redirectAttributes.addFlashAttribute("successMessage", "Category updated successfully!");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error saving category: " + e.getMessage());
        }
        return "redirect:/admin/categories";
    }
    
    @PostMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.deleteCategory(id);
            redirectAttributes.addFlashAttribute("successMessage", "Category deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting category: " + e.getMessage());
        }
        return "redirect:/admin/categories";
    }
    
    // ============= ORDERS MANAGEMENT =============
    @GetMapping("/orders")
    public String manageOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            HttpSession session,
            Model model
    ) {
        if (!checkAdminAccess(session)) {
            return "redirect:/login";
        }
        
        User admin = (User) session.getAttribute("user");
        model.addAttribute("admin", admin);
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Order> orders = orderService.getAllOrdersPaged(pageable);
        
        model.addAttribute("orders", orders);
        model.addAttribute("selectedStatus", status);
        
        return "admin/orders";
    }
    
    @GetMapping("/orders/{id}")
    public String viewOrder(@PathVariable Integer id, HttpSession session, Model model) {
        if (!checkAdminAccess(session)) {
            return "redirect:/login";
        }
        
        User admin = (User) session.getAttribute("user");
        model.addAttribute("admin", admin);
        
        Order order = orderService.getOrderById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        model.addAttribute("order", order);
        
        return "admin/order-detail";
    }
    
    @PostMapping("/orders/{id}/update-status")
    public String updateOrderStatus(
            @PathVariable Integer id,
            @RequestParam String status,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Order order = orderService.getOrderById(id)
                    .orElseThrow(() -> new RuntimeException("Order not found"));
            order.setStatus(status);
            orderService.updateOrder(id, order);
            redirectAttributes.addFlashAttribute("successMessage", "Order status updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating order: " + e.getMessage());
        }
        return "redirect:/admin/orders/" + id;
    }
    
    // ============= USERS MANAGEMENT =============
    @GetMapping("/users")
    public String manageUsers(HttpSession session, Model model) {
        if (!checkAdminAccess(session)) {
            return "redirect:/login";
        }
        
        User admin = (User) session.getAttribute("user");
        model.addAttribute("admin", admin);
        model.addAttribute("users", userService.getAllUsers());
        
        return "admin/users";
    }
    
    @PostMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable Integer id, HttpSession session, RedirectAttributes redirectAttributes) {
        User admin = (User) session.getAttribute("user");
        if (admin.getId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "You cannot delete your own account!");
            return "redirect:/admin/users";
        }
        
        try {
            userService.deleteUser(id);
            redirectAttributes.addFlashAttribute("successMessage", "User deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting user: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }
    
    // Exception handler for file upload size exceeded
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxSizeException(MaxUploadSizeExceededException exc, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", 
            "File quá lớn! Vui lòng chọn ảnh nhỏ hơn. Mỗi ảnh tối đa 50MB, tổng tất cả ảnh tối đa 500MB.");
        return "redirect:/admin/products";
    }
    
    // ============= ALTERNATIVE METHOD: Using ProductImage Entity =============
    // Uncomment this method to use ProductImage entity approach instead of galleryImages string
    /*
    @PostMapping("/products/save-v2")
    public String saveProductWithImages(@ModelAttribute Product product,
                                       @RequestPart(value = "imageFile", required = false) MultipartFile imageFile,
                                       @RequestPart(value = "galleryFiles", required = false) List<MultipartFile> galleryFiles,
                                       @RequestParam(value = "categoryId", required = false) Integer categoryId,
                                       RedirectAttributes redirectAttributes) {
        try {
            System.out.println("=== Saving Product (v2 with ProductImage entity) ===");
            
            // Set category
            if (categoryId != null) {
                Category category = categoryService.getCategoryById(categoryId)
                    .orElseThrow(() -> new RuntimeException("Category not found"));
                product.setCategory(category);
            }
            
            // Handle main image
            if (imageFile != null && !imageFile.isEmpty()) {
                String filename = saveImage(imageFile);
                product.setImageUrl(filename);
            }
            
            // Save product first
            Product savedProduct;
            if (product.getId() == null) {
                savedProduct = productService.createProduct(product);
            } else {
                savedProduct = productService.updateProduct(product.getId(), product);
            }
            
            // Handle gallery images using ProductImage entity
            if (galleryFiles != null && !galleryFiles.isEmpty()) {
                int order = 0;
                for (MultipartFile file : galleryFiles) {
                    if (!file.isEmpty()) {
                        String filename = saveImage(file);
                        
                        ProductImage productImage = new ProductImage();
                        productImage.setProduct(savedProduct);
                        productImage.setImageUrl(filename);
                        productImage.setIsMain(false);
                        productImage.setDisplayOrder(order++);
                        
                        productImageService.saveProductImage(productImage);
                        System.out.println("Gallery image saved: " + filename + " (order: " + order + ")");
                    }
                }
            }
            
            redirectAttributes.addFlashAttribute("successMessage", 
                product.getId() == null ? "Product created successfully!" : "Product updated successfully!");
            
        } catch (Exception e) {
            System.err.println("Error saving product: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Error saving product: " + e.getMessage());
        }
        return "redirect:/admin/products";
    }
    */
}

