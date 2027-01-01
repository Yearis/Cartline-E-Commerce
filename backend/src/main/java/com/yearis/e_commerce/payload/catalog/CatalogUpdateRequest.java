package com.yearis.e_commerce.payload.catalog;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class CatalogUpdateRequest {

    private String name;

    private String brand;

    private String description;

    private List<String> categories;

    private Map<String, Object> attributes;

    private List<String> imageUrls;
}
