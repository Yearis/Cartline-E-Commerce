package com.yearis.e_commerce.payload.catalog;

import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
public class CatalogResponse {

    private String id;

    private String name;

    private String brand;

    private String description;

    private List<String> categories;

    private Map<String, Object> attributes;

    private List<CatalogVariantResponse> variants;

    private List<String> imageUrls;

    private Double averageRating;

    private Long reviewCount;

    private Instant createdAt;

    private Instant updatedAt;
}
