package com.example.do_an_01.service;

import com.example.do_an_01.entity.Cart;
import com.example.do_an_01.entity.CartItem;
import com.example.do_an_01.entity.Product;
import com.example.do_an_01.repository.CartItemRepository;
import com.example.do_an_01.repository.CartRepository;
import com.example.do_an_01.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CartItemService {
    
    @Autowired
    private CartItemRepository cartItemRepository;
    
    @Autowired
    private CartRepository cartRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @PersistenceContext
    private EntityManager entityManager;
    
    public List<CartItem> getAllCartItems() {
        return cartItemRepository.findAll();
    }
    
    public Optional<CartItem> getCartItemById(Integer id) {
        return cartItemRepository.findById(id);
    }
    
    public List<CartItem> getCartItemsByCartId(Integer cartId) {
        return cartItemRepository.findByCartId(cartId);
    }
    
    public CartItem createCartItem(CartItem cartItem) {
        return cartItemRepository.save(cartItem);
    }
    
    public CartItem updateCartItem(Integer id, CartItem cartItemDetails) {
        CartItem cartItem = cartItemRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("CartItem not found with id: " + id));
        
        cartItem.setCart(cartItemDetails.getCart());
        cartItem.setProduct(cartItemDetails.getProduct());
        cartItem.setQuantity(cartItemDetails.getQuantity());
        cartItem.setColor(cartItemDetails.getColor());
        cartItem.setSize(cartItemDetails.getSize());
        
        return cartItemRepository.save(cartItem);
    }
    
    public CartItem updateCartItemQuantity(Integer cartItemId, Integer quantity) {
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new RuntimeException("CartItem not found with id: " + cartItemId));
        
        cartItem.setQuantity(quantity);
        return cartItemRepository.save(cartItem);
    }
    
    public CartItem addItemToCart(Integer cartId, Integer productId, Integer quantity) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new RuntimeException("Cart not found with id: " + cartId));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + productId));
        
        CartItem cartItem = new CartItem();
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantity(quantity);
        return cartItemRepository.save(cartItem);
    }
    
    public void deleteCartItem(Integer id) {
        System.out.println("CartItemService: Deleting cart item with ID: " + id);
        CartItem cartItem = cartItemRepository.findById(id).orElse(null);
        if (cartItem != null) {
            System.out.println("CartItemService: Found cart item, removing from cart");
            // Remove from cart's collection first
            if (cartItem.getCart() != null) {
                cartItem.getCart().getCartItems().remove(cartItem);
            }
            // Then delete from database
            cartItemRepository.delete(cartItem);
            entityManager.flush();
            System.out.println("CartItemService: Cart item deleted successfully");
        } else {
            System.out.println("CartItemService: Cart item not found");
        }
    }
}
