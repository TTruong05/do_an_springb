-- Fix product image paths to include 'uploads/' prefix
-- Run this script in phpMyAdmin to update existing products

-- Update product ID 13 (and any other products with incorrect paths)
-- First, check current paths
SELECT id, name, image_url, gallery_images FROM products WHERE id = 13;

-- Update to correct path format
-- Change from 'products/filename.jpg' to 'uploads/products/filename.jpg'
UPDATE products 
SET image_url = CONCAT('uploads/', image_url)
WHERE image_url NOT LIKE 'uploads/%' 
  AND image_url IS NOT NULL 
  AND image_url != '';

-- Update gallery images as well
UPDATE products 
SET gallery_images = CONCAT('uploads/', gallery_images)
WHERE gallery_images NOT LIKE 'uploads/%' 
  AND gallery_images IS NOT NULL 
  AND gallery_images != '';

-- Verify the changes
SELECT id, name, image_url, gallery_images FROM products ORDER BY id DESC LIMIT 5;
