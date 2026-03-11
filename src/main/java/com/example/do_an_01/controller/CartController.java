package com.example.do_an_01.controller;

import com.example.do_an_01.entity.Cart;
import com.example.do_an_01.entity.CartItem;
import com.example.do_an_01.entity.User;
import com.example.do_an_01.service.CartService;
import com.example.do_an_01.service.CartItemService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class CartController {
    
    @Autowired
    private CartService cartService;
    
    @Autowired
    private CartItemService cartItemService;
    
    // Web MVC endpoint for shopping cart page
    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        model.addAttribute("user", user);
        
        // Get or create cart for user
        Cart cart = cartService.getOrCreateCartForUser(user.getId());
        List<CartItem> cartItems = cart.getCartItems();
        
        // Calculate totals
        BigDecimal subtotal = cartService.calculateSubtotal(cartItems);
        int totalItems = cartItems.stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
        
        model.addAttribute("cart", cart);
        model.addAttribute("cartItems", cartItems);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("totalItems", totalItems);
        
        return "shopping-cart";
    }
    
    // Add item to cart
    @PostMapping("/cart/add")
    public String addToCart(
            @RequestParam Integer productId,
            @RequestParam(defaultValue = "1") Integer quantity,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) String size,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        try {
            cartService.addItemToCart(user.getId(), productId, quantity, color, size);
            redirectAttributes.addFlashAttribute("successMessage", "Product added to cart successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to add product to cart: " + e.getMessage());
        }
        
        return "redirect:/cart";
    }
    
    // Update cart item quantity
    @PostMapping("/cart/update/{cartItemId}")
    public String updateCartItem(
            @PathVariable Integer cartItemId,
            @RequestParam Integer quantity,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        try {
            System.out.println("Update cart item - ID: " + cartItemId + ", Quantity: " + quantity);
            // If quantity is 0 or less, remove the item
            if (quantity <= 0) {
                System.out.println("Deleting cart item with ID: " + cartItemId);
                cartItemService.deleteCartItem(cartItemId);
                redirectAttributes.addFlashAttribute("successMessage", "Item removed from cart!");
            } else {
                System.out.println("Updating cart item quantity to: " + quantity);
                cartItemService.updateCartItemQuantity(cartItemId, quantity);
                redirectAttributes.addFlashAttribute("successMessage", "Cart updated successfully!");
            }
        } catch (Exception e) {
            System.out.println("Error updating cart: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to update cart: " + e.getMessage());
        }
        
        return "redirect:/cart";
    }
    
    // Remove item from cart
    @PostMapping("/cart/remove/{cartItemId}")
    public String removeCartItem(
            @PathVariable Integer cartItemId,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        try {
            cartItemService.deleteCartItem(cartItemId);
            redirectAttributes.addFlashAttribute("successMessage", "Item removed from cart!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to remove item: " + e.getMessage());
        }
        
        return "redirect:/cart";
    }
    
    // Clear all items from cart
    @PostMapping("/cart/clear")
    public String clearCart(
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        try {
            Cart cart = cartService.getOrCreateCartForUser(user.getId());
            // Create a copy of the list to avoid ConcurrentModificationException
            List<CartItem> itemsToDelete = new java.util.ArrayList<>(cart.getCartItems());
            // Delete all cart items
            for (CartItem item : itemsToDelete) {
                cartItemService.deleteCartItem(item.getId());
            }
            redirectAttributes.addFlashAttribute("successMessage", "Cart cleared successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to clear cart: " + e.getMessage());
        }
        
        return "redirect:/cart";
    }
    
    // REST API endpoints
    @RestController
    @RequestMapping("/api/carts")
    @CrossOrigin(origins = "*")
    public static class CartRestController {
        
        @Autowired
        private CartService cartService;
        
        @GetMapping
        public ResponseEntity<List<Cart>> getAllCarts() {
            List<Cart> carts = cartService.getAllCarts();
            return ResponseEntity.ok(carts);
        }
        
        @GetMapping("/{id}")
        public ResponseEntity<Cart> getCartById(@PathVariable Integer id) {
            return cartService.getCartById(id)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        
        @GetMapping("/user/{userId}")
        public ResponseEntity<Cart> getCartByUserId(@PathVariable Integer userId) {
            return cartService.getCartByUserId(userId)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        
        @PostMapping
        public ResponseEntity<Cart> createCart(@RequestBody Cart cart) {
            Cart createdCart = cartService.createCart(cart);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdCart);
        }
        
        @PutMapping("/{id}")
        public ResponseEntity<Cart> updateCart(@PathVariable Integer id, @RequestBody Cart cart) {
            try {
                Cart updatedCart = cartService.updateCart(id, cart);
                return ResponseEntity.ok(updatedCart);
            } catch (RuntimeException e) {
                return ResponseEntity.notFound().build();
            }
        }
        
        @DeleteMapping("/{id}")
        public ResponseEntity<Void> deleteCart(@PathVariable Integer id) {
            cartService.deleteCart(id);
            return ResponseEntity.noContent().build();
        }
    }
    
    // REST API endpoint for mobile app (singular /api/cart)
    @RestController
    @RequestMapping("/api/cart")
    @CrossOrigin(origins = "*")
    public static class CartMobileRestController {
        
        @Autowired
        private CartService cartService;
        
        @Autowired
        private CartItemService cartItemService;
        
        // GET /api/cart/{userId} - get cart by userId
        @GetMapping("/{userId}")
        public ResponseEntity<Cart> getCartByUserId(@PathVariable Integer userId) {
            return cartService.getCartByUserId(userId)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        
        // POST /api/cart - create a new cart with {"userId": X}
        @PostMapping
        public ResponseEntity<Cart> createCart(@RequestBody java.util.Map<String, Integer> body) {
            Integer userId = body.get("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().build();
            }
            // Check if cart already exists for this user
            return cartService.getCartByUserId(userId)
                    .map(existingCart -> ResponseEntity.ok(existingCart))
                    .orElseGet(() -> {
                        Cart cart = new Cart();
                        cart.setUserId(userId);
                        Cart createdCart = cartService.createCart(cart);
                        return ResponseEntity.status(HttpStatus.CREATED).body(createdCart);
                    });
        }
        
        // POST /api/cart/add - thêm sản phẩm vào giỏ hàng
        @PostMapping("/add")
        public ResponseEntity<CartItem> addToCart(@RequestBody java.util.Map<String, Object> body) {
            Integer cartId = (Integer) body.get("cartId");
            Integer productId = (Integer) body.get("productId");
            Integer quantity = body.get("quantity") != null ? (Integer) body.get("quantity") : 1;
            try {
                CartItem item = cartItemService.addItemToCart(cartId, productId, quantity);
                return ResponseEntity.ok(item);
            } catch (Exception e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
            }
        }
        
        // PUT /api/cart/update/{itemId} - cập nhật số lượng
        @PutMapping("/update/{itemId}")
        public ResponseEntity<CartItem> updateCartItem(
                @PathVariable Integer itemId,
                @RequestBody java.util.Map<String, Object> body) {
            Integer quantity = (Integer) body.get("quantity");
            try {
                CartItem updated = cartItemService.updateCartItemQuantity(itemId, quantity);
                return ResponseEntity.ok(updated);
            } catch (Exception e) {
                return ResponseEntity.notFound().build();
            }
        }
        
        // DELETE /api/cart/remove/{itemId} - xóa sản phẩm khỏi giỏ
        @DeleteMapping("/remove/{itemId}")
        public ResponseEntity<Void> removeCartItem(@PathVariable Integer itemId) {
            cartItemService.deleteCartItem(itemId);
            return ResponseEntity.noContent().build();
        }
    }
}
