package com.example.do_an_01.repository;

import com.example.do_an_01.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Integer> {
    List<Order> findByUserId(Integer userId);
    Page<Order> findByUserId(Integer userId, Pageable pageable);
    Page<Order> findByUserIdAndStatus(Integer userId, String status, Pageable pageable);
    
    // Count orders by status
    long countByStatus(String status);
    
    // Find orders created after a date
    List<Order> findByCreatedAtAfter(LocalDateTime date);
    
    // Count orders created after a date
    long countByCreatedAtAfter(LocalDateTime date);
}
