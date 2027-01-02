package com.yearis.e_commerce.service.cloudinary;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CloudinaryService {

    List<String> uploadImages(List<MultipartFile> files, String folder);

    void deleteImages(List<String> imageUrls);
}
