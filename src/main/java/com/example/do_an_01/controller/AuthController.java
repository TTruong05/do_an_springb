package com.example.do_an_01.controller;

import com.example.do_an_01.dto.LoginDTO;
import com.example.do_an_01.dto.RegisterDTO;
import com.example.do_an_01.entity.User;
import com.example.do_an_01.entity.Category;
import com.example.do_an_01.entity.Product;
import com.example.do_an_01.service.UserService;
import com.example.do_an_01.service.CategoryService;
import com.example.do_an_01.service.ProductService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
public class AuthController {
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private CategoryService categoryService;
    
    @Autowired
    private ProductService productService;
    
    // Trang chủ
    @GetMapping("/")
    public String home(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            model.addAttribute("user", user);
        }
        
        // Lấy tất cả categories
        List<Category> categories = categoryService.getAllCategories();
        model.addAttribute("categories", categories);
        
        // Lấy 8 sản phẩm featured (có thể là sản phẩm mới nhất hoặc được xem nhiều nhất)
        List<Product> featuredProducts = productService.getAllProducts();
        if (featuredProducts.size() > 8) {
            featuredProducts = featuredProducts.subList(0, 8);
        }
        model.addAttribute("featuredProducts", featuredProducts);
        
        return "home";
    }
    
    // Hiển thị trang login
    @GetMapping("/login")
    public String showLoginPage(Model model, HttpSession session) {
        // Nếu đã đăng nhập, chuyển đến dashboard
        if (session.getAttribute("user") != null) {
            return "redirect:/dashboard";
        }
        model.addAttribute("loginDTO", new LoginDTO());
        return "login";
    }
    
    // Xử lý đăng nhập
    @PostMapping("/login")
    public String login(@Valid @ModelAttribute LoginDTO loginDTO,
                       BindingResult result,
                       HttpSession session,
                       RedirectAttributes redirectAttributes,
                       Model model) {
        
        if (result.hasErrors()) {
            return "login";
        }
        
        // Kiểm tra thông tin đăng nhập
        Optional<User> userOptional = userService.getUserByEmail(loginDTO.getEmail());
        
        if (userOptional.isEmpty() || !userService.validateLogin(loginDTO.getEmail(), loginDTO.getPassword())) {
            model.addAttribute("error", "Invalid email or password");
            model.addAttribute("email", loginDTO.getEmail());
            return "login";
        }
        
        User user = userOptional.get();
        
        // Lưu thông tin user vào session
        session.setAttribute("user", user);
        session.setAttribute("userId", user.getId());
        session.setAttribute("userEmail", user.getEmail());
        session.setAttribute("userRole", user.getRole());
        
        // Thiết lập thời gian session nếu chọn "Remember me"
        if (loginDTO.getRememberMe() != null && loginDTO.getRememberMe()) {
            session.setMaxInactiveInterval(30 * 24 * 60 * 60); // 30 days
        } else {
            session.setMaxInactiveInterval(60 * 60); // 1 hour
        }
        
        redirectAttributes.addFlashAttribute("success", "Welcome back, " + user.getEmail() + "!");
        
        // Redirect based on role
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            return "redirect:/admin/dashboard";
        }
        
        return "redirect:/";
    }
    
    // Hiển thị trang đăng ký
    @GetMapping("/register")
    public String showRegisterPage(Model model, HttpSession session) {
        // Nếu đã đăng nhập, chuyển đến home
        if (session.getAttribute("user") != null) {
            return "redirect:/";
        }
        model.addAttribute("registerDTO", new RegisterDTO());
        return "register";
    }
    
    // Xử lý đăng ký
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute RegisterDTO registerDTO,
                          BindingResult result,
                          RedirectAttributes redirectAttributes,
                          Model model) {
        
        if (result.hasErrors()) {
            return "register";
        }
        
        // Kiểm tra email đã tồn tại
        if (userService.existsByEmail(registerDTO.getEmail())) {
            model.addAttribute("error", "Email already exists");
            return "register";
        }
        
        // Kiểm tra password và confirm password
        if (!registerDTO.getPassword().equals(registerDTO.getConfirmPassword())) {
            model.addAttribute("error", "Passwords do not match");
            return "register";
        }
        
        // Tạo user mới
        User user = new User();
        user.setUsername(registerDTO.getUsername());
        user.setEmail(registerDTO.getEmail());
        user.setPassword(registerDTO.getPassword()); // Trong thực tế nên mã hóa password
        user.setRole("USER");
        
        userService.createUser(user);
        
        redirectAttributes.addFlashAttribute("success", "Registration successful! Please login.");
        return "redirect:/login";
    }
    
    // Dashboard
    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        
        if (user == null) {
            return "redirect:/login";
        }
        
        model.addAttribute("user", user);
        return "dashboard";
    }
    
    // Đăng xuất
    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("success", "You have been logged out successfully");
        return "redirect:/login";
    }
    
    // Trang quên mật khẩu (placeholder)
    @GetMapping("/forgot-password")
    public String forgotPassword() {
        return "forgot-password";
    }
    
    // Route /products đã chuyển sang ProductController
}
