package com.yearis.e_commerce.payload.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class CatalogRequest {

    @NotBlank(message = "Product name is required")
    private String name;

    @NotBlank(message = "Brand is required")
    private String brand;

    @NotBlank(message = "Description is required")
    private String description;

    @NotEmpty(message = "At least one category is required")
    private List<String> categories = new ArrayList<>();

    private Map<String, Object> attributes = new HashMap<>();

    @Valid
    private List<CatalogVariantRequest> variants = new ArrayList<>();

    private List<String> imageUrls = new ArrayList<>();
}


/*
    How image upload works

    user sees upload button and selects the image files
    the browser keeps actual file obj for sometime
    and passes their url to server once the request hits the backend and starts 
    processing it uploads to cloudinary and then those previews are gone from browser
    and real images uploaded
    which are shown in response
 */
