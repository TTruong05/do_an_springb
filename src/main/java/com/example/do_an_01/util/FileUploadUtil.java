package com.example.do_an_01.util;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Component
public class FileUploadUtil {
    
    // Thư mục uploads ngoài project (có thể thay đổi trong production)
    private static final String UPLOAD_DIR = "uploads/";
    
    // Thư mục static images trong resources (built vào JAR)
    private static final String STATIC_DIR = "src/main/resources/static/images/";
    
    /**
     * Upload file vào thư mục uploads/ (ngoài project)
     * Phù hợp cho môi trường production
     */
    public String uploadFile(MultipartFile file, String subDirectory) throws IOException {
        if (file.isEmpty()) {
            throw new IOException("Failed to store empty file.");
        }
        
        // Tạo tên file unique
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String newFilename = UUID.randomUUID().toString() + extension;
        
        // Tạo đường dẫn đầy đủ
        Path uploadPath = Paths.get(UPLOAD_DIR + subDirectory);
        
        // Tạo thư mục nếu chưa tồn tại
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }
        
        // Copy file vào thư mục
        Path filePath = uploadPath.resolve(newFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        
        // Trả về URL để lưu vào database
        return "/uploads/" + subDirectory + "/" + newFilename;
    }
    
    /**
     * Upload file vào thư mục static/images/ (trong resources)
     * Phù hợp cho development và file tĩnh
     */
    public String uploadToStatic(MultipartFile file, String subDirectory) throws IOException {
        if (file.isEmpty()) {
            throw new IOException("Failed to store empty file.");
        }
        
        // Tạo tên file unique
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String newFilename = UUID.randomUUID().toString() + extension;
        
        // Tạo đường dẫn đầy đủ
        Path uploadPath = Paths.get(STATIC_DIR + subDirectory);
        
        // Tạo thư mục nếu chưa tồn tại
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }
        
        // Copy file vào thư mục
        Path filePath = uploadPath.resolve(newFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        
        // Trả về URL để lưu vào database
        return "/images/" + subDirectory + "/" + newFilename;
    }
    
    /**
     * Xóa file
     */
    public void deleteFile(String fileUrl) throws IOException {
        if (fileUrl == null || fileUrl.isEmpty()) {
            return;
        }
        
        // Xác định file path từ URL
        Path filePath;
        if (fileUrl.startsWith("/uploads/")) {
            filePath = Paths.get(UPLOAD_DIR + fileUrl.substring(9));
        } else if (fileUrl.startsWith("/images/")) {
            filePath = Paths.get(STATIC_DIR + fileUrl.substring(8));
        } else {
            return;
        }
        
        // Xóa file nếu tồn tại
        Files.deleteIfExists(filePath);
    }
}
