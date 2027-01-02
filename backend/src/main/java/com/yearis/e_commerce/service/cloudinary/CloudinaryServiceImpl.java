package com.yearis.e_commerce.service.cloudinary;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.yearis.e_commerce.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CloudinaryServiceImpl implements CloudinaryService {

    private final Cloudinary cloudinary;

    @Override
    public List<String> uploadImages(List<MultipartFile> files, String folder) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }

        List<String> uploadedUrls = new ArrayList<>();

        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }

            String contentType = file.getContentType();

            if (contentType == null || !contentType.startsWith("image/")) {
                throw new BadRequestException("Only image files are allowed.");
            }

            try {
                String publicId = folder + "/" + UUID.randomUUID();

                Map<?, ?> uploadResult = cloudinary.uploader().upload(
                        file.getBytes(),

                        ObjectUtils.asMap(
                                "asset_folder", folder,
                                "public_id", publicId,
                                "resource_type", "image"
                        )
                );

                uploadedUrls.add((String) uploadResult.get("secure_url"));
            } catch (IOException e) {
                log.error("Failed to upload image to Cloudinary: {}", e.getMessage());

                throw new RuntimeException("Failed to upload image", e);
            }
        }

        return uploadedUrls;
    }

    @Override
    public void deleteImages(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return;
        }

        for (String url : imageUrls) {
            String publicId = extractPublicId(url);

            if (publicId == null) {
                continue;
            }

            try {
                cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            } catch (IOException e) {
                log.warn("Failed to delete Cloudinary image {}: {}", publicId, e.getMessage());
            }
        }
    }

    private String extractPublicId(String url) {
        if (url == null || !url.contains("/upload/")) {
            return null;
        }

        String afterUpload = url.substring(url.indexOf("/upload/") + "/upload/".length());
        
        // Strip optional version segment like v1700000000/
        if (afterUpload.startsWith("v") && afterUpload.contains("/")) {
            String possibleVersion = afterUpload.substring(1, afterUpload.indexOf("/"));
            
            if (possibleVersion.chars().allMatch(Character::isDigit)) {
                afterUpload = afterUpload.substring(afterUpload.indexOf("/") + 1);
            }
        }

        int dotIdx = afterUpload.lastIndexOf('.');
        
        return dotIdx > 0 ? afterUpload.substring(0, dotIdx) : afterUpload;
    }
}
