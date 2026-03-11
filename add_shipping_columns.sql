-- Add shipping information columns to orders table
ALTER TABLE orders 
ADD COLUMN first_name VARCHAR(255),
ADD COLUMN last_name VARCHAR(255),
ADD COLUMN email VARCHAR(255),
ADD COLUMN phone VARCHAR(50),
ADD COLUMN address VARCHAR(500),
ADD COLUMN city VARCHAR(255),
ADD COLUMN postal_code VARCHAR(20),
ADD COLUMN notes TEXT;
