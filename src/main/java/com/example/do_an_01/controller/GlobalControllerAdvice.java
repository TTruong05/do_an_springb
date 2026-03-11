package com.example.do_an_01.controller;

import com.example.do_an_01.entity.User;
import com.example.do_an_01.service.CategoryService;
import com.example.do_an_01.service.CartService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalControllerAdvice {
    
    @Autowired
    private CategoryService categoryService;
    
    @Autowired
    private CartService cartService;
    
    @ModelAttribute
    public void addGlobalAttributes(Model model, HttpSession session) {
        // Add categories for dropdown
        model.addAttribute("categories", categoryService.getAllCategories());
        
        // Add cart item count (only for non-admin users)
        User user = (User) session.getAttribute("user");
        if (user != null && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            try {
                var cart = cartService.getOrCreateCartForUser(user.getId());
                int cartItemCount = 0;
                if (cart.getCartItems() != null) {
                    cartItemCount = cart.getCartItems().stream()
                            .mapToInt(item -> item.getQuantity())
                            .sum();
                }
                model.addAttribute("cartItemCount", cartItemCount);
            } catch (Exception e) {
                model.addAttribute("cartItemCount", 0);
            }
        } else {
            model.addAttribute("cartItemCount", 0);
        }
    }
}
