package com.yearis.e_commerce.payload.catalog;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class CatalogVariantResponse {

    private String variantId;

    private Map<String, String> attributes;

    private List<String> imageUrls;
}
