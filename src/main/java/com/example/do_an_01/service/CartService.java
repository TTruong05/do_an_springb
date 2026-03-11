package com.example.do_an_01.service;

import com.example.do_an_01.entity.Cart;
import com.example.do_an_01.entity.CartItem;
import com.example.do_an_01.entity.Product;
import com.example.do_an_01.repository.CartRepository;
import com.example.do_an_01.repository.CartItemRepository;
import com.example.do_an_01.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class CartService {
    
    @Autowired
    private CartRepository cartRepository;
    
    @Autowired
    private CartItemRepository cartItemRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    public List<Cart> getAllCarts() {
        return cartRepository.findAll();
    }
    
    public Optional<Cart> getCartById(Integer id) {
        return cartRepository.findById(id);
    }
    
    public Optional<Cart> getCartByUserId(Integer userId) {
        return cartRepository.findByUserId(userId);
    }
    
    public Cart createCart(Cart cart) {
        return cartRepository.save(cart);
    }
    
    public Cart updateCart(Integer id, Cart cartDetails) {
        Cart cart = cartRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cart not found with id: " + id));
        
        cart.setUserId(cartDetails.getUserId());
        
        return cartRepository.save(cart);
    }
    
    public void deleteCart(Integer id) {
        cartRepository.deleteById(id);
    }
    
    // Get or create cart for user
    @Transactional
    public Cart getOrCreateCartForUser(Integer userId) {
        Optional<Cart> existingCart = cartRepository.findByUserId(userId);
        
        if (existingCart.isPresent()) {
            return existingCart.get();
        }
        
        Cart newCart = new Cart();
        newCart.setUserId(userId);
        return cartRepository.save(newCart);
    }
    
    // Add item to cart
    @Transactional
    public CartItem addItemToCart(Integer userId, Integer productId, Integer quantity, String color, String size) {
        Cart cart = getOrCreateCartForUser(userId);
        
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + productId));
        
        // Check if item already exists in cart with same product, color, and size
        Optional<CartItem> existingItem = cart.getCartItems().stream()
                .filter(item -> 
                    item.getProduct().getId().equals(productId) &&
                    (color == null || color.equals(item.getColor())) &&
                    (size == null || size.equals(item.getSize()))
                )
                .findFirst();
        
        if (existingItem.isPresent()) {
            // Update quantity
            CartItem item = existingItem.get();
            item.setQuantity(item.getQuantity() + quantity);
            return cartItemRepository.save(item);
        } else {
            // Create new cart item
            CartItem newItem = new CartItem();
            newItem.setCart(cart);
            newItem.setProduct(product);
            newItem.setQuantity(quantity);
            newItem.setColor(color);
            newItem.setSize(size);
            return cartItemRepository.save(newItem);
        }
    }
    
    // Calculate subtotal
    public BigDecimal calculateSubtotal(List<CartItem> cartItems) {
        return cartItems.stream()
                .map(item -> item.getProduct().getPrice()
                        .multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    
    // Clear cart
    @Transactional
    public void clearCart(Integer cartId) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new RuntimeException("Cart not found with id: " + cartId));
        
        cartItemRepository.deleteAll(cart.getCartItems());
    }
}
