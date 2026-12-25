package com.demo.wellness_center.infra;


import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class CloudinaryService {

    public record Uploaded(String url, String publicId) {}

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final Cloudinary cloudinary;

    /** Uploads an image into the given folder and returns its secure URL and public id. */
    public Uploaded upload(MultipartFile file, String folder) {
        validate(file);
        try {
            Map<?, ?> r = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", folder,
                    "resource_type", "image"));
            return new Uploaded((String) r.get("secure_url"), (String) r.get("public_id"));
        } catch (Exception e) {
            log.error("Cloudinary upload failed: {}", e.getMessage());
            throw new GlobalExceptionHandler.ExternalServiceException("Image upload failed. Please try again later");
        }
    }

    /** Folder for application-wide images, e.g. section "HOME" -> wellness-center/application/home */
    public String applicationFolder(String section) {
        return "wellness-center/application/" + section.toLowerCase();
    }

    /** Never throws: a failed cleanup must not break the request that already succeeded. */
    public void deleteQuietly(String publicId) {
        if (publicId == null || publicId.isBlank()) return;
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("invalidate", true));
        } catch (Exception e) {
            log.warn("Could not delete Cloudinary asset {}: {}", publicId, e.getMessage());
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new GlobalExceptionHandler.InvalidOperationException("Image file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new GlobalExceptionHandler.InvalidOperationException("Image must be 5 MB or smaller");
        }
        if (file.getContentType() == null || !TYPES.contains(file.getContentType().toLowerCase())) {
            throw new GlobalExceptionHandler.InvalidOperationException("Only JPEG, PNG or WEBP images are allowed");
        }
    }

}