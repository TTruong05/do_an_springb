package com.example.do_an_01.controller;

import com.example.do_an_01.entity.Order;
import com.example.do_an_01.entity.User;
import com.example.do_an_01.service.CartService;
import com.example.do_an_01.service.OrderService;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class OrderController {
    
    @Autowired
    private OrderService orderService;
    
    @Autowired
    private CartService cartService;
    
    // Checkout page
    @GetMapping("/checkout")
    public String checkoutPage(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        model.addAttribute("user", user);
        
        // Get cart items
        var cart = cartService.getOrCreateCartForUser(user.getId());
        var cartItems = cart.getCartItems();
        
        if (cartItems.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Your cart is empty!");
            return "redirect:/cart";
        }
        
        var subtotal = cartService.calculateSubtotal(cartItems);
        
        model.addAttribute("cart", cart);
        model.addAttribute("cartItems", cartItems);
        model.addAttribute("subtotal", subtotal);
        
        return "checkout";
    }
    
    // Process checkout
    @PostMapping("/checkout/process")
    public String processCheckout(
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String address,
            @RequestParam String city,
            @RequestParam String postalCode,
            @RequestParam(required = false) String notes,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        try {
            Order order = orderService.createOrderFromCart(
                user.getId(), 
                firstName, 
                lastName, 
                email, 
                phone, 
                address, 
                city, 
                postalCode, 
                notes
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Order placed successfully! Order code: " + order.getCode());
            return "redirect:/orders";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to place order: " + e.getMessage());
            return "redirect:/checkout";
        }
    }
    
    // Order history page
    @GetMapping("/orders")
    public String orderHistory(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session,
            Model model
    ) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        model.addAttribute("user", user);
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Order> orderPage;
        
        if (status != null && !status.isEmpty()) {
            orderPage = orderService.getOrdersByUserIdAndStatus(user.getId(), status, pageable);
        } else {
            orderPage = orderService.getOrdersByUserIdPaged(user.getId(), pageable);
        }
        
        model.addAttribute("orders", orderPage);
        model.addAttribute("selectedStatus", status);
        
        return "user-order-history";
    }
    
    // Order detail page
    @GetMapping("/orders/{id}")
    public String orderDetail(
            @PathVariable Integer id,
            HttpSession session,
            Model model
    ) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        Order order = orderService.getOrderById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        
        // Security check: user can only view their own orders
        if (!order.getUserId().equals(user.getId())) {
            return "redirect:/orders";
        }
        
        model.addAttribute("user", user);
        model.addAttribute("order", order);
        
        return "order-detail";
    }
    
    // REST API endpoints
    @RestController
    @RequestMapping("/api/orders")
    @CrossOrigin(origins = "*")
    public static class OrderRestController {
        
        @Autowired
        private OrderService orderService;
        
        @GetMapping
        public ResponseEntity<List<Order>> getAllOrders() {
            List<Order> orders = orderService.getAllOrders();
            return ResponseEntity.ok(orders);
        }
        
        @GetMapping("/{id}")
        public ResponseEntity<Order> getOrderById(@PathVariable Integer id) {
            return orderService.getOrderById(id)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        
        @GetMapping("/user/{userId}")
        public ResponseEntity<List<Order>> getOrdersByUserId(@PathVariable Integer userId) {
            List<Order> orders = orderService.getOrdersByUserId(userId);
            return ResponseEntity.ok(orders);
        }
        
        @PostMapping
        public ResponseEntity<Order> createOrder(@RequestBody Order order) {
            try {
                Order createdOrder = orderService.createOrderFromCart(
                    order.getUserId(),
                    order.getFirstName(),
                    order.getLastName(),
                    order.getEmail(),
                    order.getPhone(),
                    order.getAddress(),
                    order.getCity(),
                    order.getPostalCode(),
                    order.getNotes()
                );
                return ResponseEntity.status(HttpStatus.CREATED).body(createdOrder);
            } catch (RuntimeException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
            }
        }
        
        @PutMapping("/{id}")
        public ResponseEntity<Order> updateOrder(@PathVariable Integer id, @RequestBody Order order) {
            try {
                Order updatedOrder = orderService.updateOrder(id, order);
                return ResponseEntity.ok(updatedOrder);
            } catch (RuntimeException e) {
                return ResponseEntity.notFound().build();
            }
        }
        
        @DeleteMapping("/{id}")
        public ResponseEntity<Void> deleteOrder(@PathVariable Integer id) {
            orderService.deleteOrder(id);
            return ResponseEntity.noContent().build();
        }
    }
}
