package com.taphoaxanh.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileUploadService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".webp");
    private static final long MAX_BYTES = 5 * 1024 * 1024; // 5MB

    public String storeRasterImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Tệp hình ảnh không được để trống.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Kích thước ảnh tối đa 5MB.");
        }

        String original = file.getOriginalFilename();
        String ext = extractExtension(original);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Chỉ chấp nhận ảnh định dạng PNG, JPG, JPEG hoặc WEBP (không cho phép SVG/script).");
        }

        byte[] bytes = file.getBytes();
        if (!matchesMagicBytes(bytes, ext)) {
            throw new IllegalArgumentException("Nội dung tệp không khớp với định dạng ảnh hợp lệ (" + ext + ").");
        }

        Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
        String filename = "prod-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8) + ext;
        Path target = uploadDir.resolve(filename).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new IllegalArgumentException("Đường dẫn tệp không hợp lệ.");
        }
        Files.write(target, bytes);
        return "/uploads/" + filename;
    }

    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
    }

    private boolean matchesMagicBytes(byte[] bytes, String ext) {
        if (bytes == null || bytes.length < 12) {
            return false;
        }
        return switch (ext) {
            case ".png" -> (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
            case ".jpg", ".jpeg" -> (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case ".webp" -> bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            default -> false;
        };
    }
}
