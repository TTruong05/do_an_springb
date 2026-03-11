-- Create admin account
-- Default password: admin123
INSERT INTO users (email, password, role, created_at) 
VALUES ('admin@springmvc.com', 'admin123', 'ADMIN', NOW())
ON DUPLICATE KEY UPDATE role = 'ADMIN';

-- You can create additional admin accounts
-- INSERT INTO users (email, password, role, created_at) 
-- VALUES ('youremail@example.com', 'yourpassword', 'ADMIN', NOW());
