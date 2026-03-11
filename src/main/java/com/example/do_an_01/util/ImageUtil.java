package com.example.do_an_01.util;

import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class ImageUtil {
    
    private static final int MAX_WIDTH = 1920;
    private static final int MAX_HEIGHT = 1920;
    private static final float QUALITY = 0.85f;
    
    /**
     * Resize ảnh nếu quá lớn để giảm dung lượng
     */
    public static byte[] resizeImageIfNeeded(MultipartFile file) throws IOException {
        // Đọc ảnh gốc
        BufferedImage originalImage = ImageIO.read(file.getInputStream());
        
        if (originalImage == null) {
            // Nếu không phải ảnh, trả về bytes gốc
            return file.getBytes();
        }
        
        int originalWidth = originalImage.getWidth();
        int originalHeight = originalImage.getHeight();
        
        // Nếu ảnh nhỏ hơn MAX, không cần resize
        if (originalWidth <= MAX_WIDTH && originalHeight <= MAX_HEIGHT) {
            return file.getBytes();
        }
        
        // Tính kích thước mới giữ tỷ lệ
        double scale = Math.min(
            (double) MAX_WIDTH / originalWidth,
            (double) MAX_HEIGHT / originalHeight
        );
        
        int newWidth = (int) (originalWidth * scale);
        int newHeight = (int) (originalHeight * scale);
        
        // Resize ảnh
        BufferedImage resizedImage = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resizedImage.createGraphics();
        
        // Cải thiện chất lượng resize
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        g.drawImage(originalImage, 0, 0, newWidth, newHeight, null);
        g.dispose();
        
        // Convert sang bytes
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        String formatName = getFormatName(file.getOriginalFilename());
        ImageIO.write(resizedImage, formatName, baos);
        
        return baos.toByteArray();
    }
    
    /**
     * Lấy format từ tên file
     */
    private static String getFormatName(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "jpg";
        }
        String ext = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
        return switch (ext) {
            case "png" -> "png";
            case "gif" -> "gif";
            case "bmp" -> "bmp";
            default -> "jpg";
        };
    }
    
    /**
     * Kiểm tra file có phải ảnh không
     */
    public static boolean isImage(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType != null && contentType.startsWith("image/");
    }
    
    /**
     * Format file size sang readable string
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp - 1);
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
