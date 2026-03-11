package com.example.do_an_01.service;

import com.example.do_an_01.entity.Cart;
import com.example.do_an_01.entity.CartItem;
import com.example.do_an_01.entity.Order;
import com.example.do_an_01.entity.OrderItem;
import com.example.do_an_01.repository.OrderItemRepository;
import com.example.do_an_01.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Random;

@Service
public class OrderService {
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private OrderItemRepository orderItemRepository;
    
    @Autowired
    private CartService cartService;
    
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }
    
    public Page<Order> getAllOrdersPaged(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }
    
    public Optional<Order> getOrderById(Integer id) {
        return orderRepository.findById(id);
    }
    
    public List<Order> getOrdersByUserId(Integer userId) {
        return orderRepository.findByUserId(userId);
    }
    
    public Page<Order> getOrdersByUserIdPaged(Integer userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable);
    }
    
    public Page<Order> getOrdersByUserIdAndStatus(Integer userId, String status, Pageable pageable) {
        return orderRepository.findByUserIdAndStatus(userId, status, pageable);
    }
    
    public Order createOrder(Order order) {
        return orderRepository.save(order);
    }
    
    public Order updateOrder(Integer id, Order orderDetails) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found with id: " + id));
        
        order.setCode(orderDetails.getCode());
        order.setStatus(orderDetails.getStatus());
        order.setUserId(orderDetails.getUserId());
        
        return orderRepository.save(order);
    }
    
    public void deleteOrder(Integer id) {
        orderRepository.deleteById(id);
    }
    
    // Create order from cart
    @Transactional
    public Order createOrderFromCart(
            Integer userId,
            String firstName,
            String lastName,
            String email,
            String phone,
            String address,
            String city,
            String postalCode,
            String notes
    ) {
        Cart cart = cartService.getOrCreateCartForUser(userId);
        List<CartItem> cartItems = cart.getCartItems();
        
        if (cartItems.isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }
        
        // Generate order code
        String orderCode = generateOrderCode();
        
        // Create order
        Order order = new Order();
        order.setCode(orderCode);
        order.setUserId(userId);
        order.setStatus("Processing");
        
        // Set shipping information
        order.setFirstName(firstName);
        order.setLastName(lastName);
        order.setEmail(email);
        order.setPhone(phone);
        order.setAddress(address);
        order.setCity(city);
        order.setPostalCode(postalCode);
        order.setNotes(notes);
        
        Order savedOrder = orderRepository.save(order);
        
        // Create order items from cart items
        for (CartItem cartItem : cartItems) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(savedOrder);
            orderItem.setProduct(cartItem.getProduct());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(cartItem.getProduct().getPrice());
            
            orderItemRepository.save(orderItem);
        }
        
        // Clear cart after order is created
        cartService.clearCart(cart.getId());
        
        return savedOrder;
    }
    
    // Generate unique order code
    private String generateOrderCode() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = new Random().nextInt(10000);
        return "ORD-" + timestamp + "-" + String.format("%04d", random);
    }
}
