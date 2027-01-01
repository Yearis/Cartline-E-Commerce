package com.yearis.e_commerce.document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;

@Document(collection = "catalog")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Catalog {
    
    @Id
    private String id;

    private String name;

    private String brand;

    private String description;

    @Builder.Default
    private List<String> categories = new ArrayList<>();

    @Builder.Default
    private Map<String, Object> attributes = new HashMap<>();

    @Builder.Default
    private List<CatalogVariant> variants = new ArrayList<>();

    @Builder.Default
    private List<String> imageUrls = new ArrayList<>();

    @Builder.Default
    private Double averageRating = 0.0;

    @Builder.Default
    private Long reviewCount = 0L;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
