package com.example.do_an_01.service;

import com.example.do_an_01.entity.ProductImage;
import com.example.do_an_01.repository.ProductImageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductImageService {
    
    @Autowired
    private ProductImageRepository productImageRepository;
    
    public List<ProductImage> getProductImages(Integer productId) {
        return productImageRepository.findByProductIdOrderByDisplayOrderAsc(productId);
    }
    
    public ProductImage saveProductImage(ProductImage productImage) {
        return productImageRepository.save(productImage);
    }
    
    @Transactional
    public void deleteProductImages(Integer productId) {
        productImageRepository.deleteByProductId(productId);
    }
    
    public void deleteProductImage(Integer imageId) {
        productImageRepository.deleteById(imageId);
    }
}
