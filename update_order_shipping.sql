-- Update existing order with test data
UPDATE orders 
SET 
    first_name = 'John',
    last_name = 'Doe',
    email = 'john.doe@example.com',
    phone = '+1234567890',
    address = '123 Main Street',
    city = 'New York',
    postal_code = '10001',
    notes = 'Please deliver between 9AM-5PM'
WHERE id = 7;  -- Replace 7 with your order ID
