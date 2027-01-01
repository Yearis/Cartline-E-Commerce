package com.yearis.e_commerce.payload.catalog;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class CatalogVariantRequest {

    @NotEmpty(message = "Variant attributes are required")
    private Map<String, String> attributes = new HashMap<>();

    private List<String> imageUrls = new ArrayList<>();
}
