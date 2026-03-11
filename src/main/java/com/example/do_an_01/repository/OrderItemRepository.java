package com.example.do_an_01.repository;

import com.example.do_an_01.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Integer> {
    List<OrderItem> findByOrderId(Integer orderId);
    
    // Get top selling products: returns [productName, totalQuantity]
    @Query("SELECT oi.product.name, SUM(oi.quantity) as totalQty FROM OrderItem oi GROUP BY oi.product.id, oi.product.name ORDER BY totalQty DESC")
    List<Object[]> findTopSellingProducts();
}
