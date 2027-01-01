package com.yearis.e_commerce.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CatalogVariant {

    @Builder.Default
    private String variantId = UUID.randomUUID().toString();

    @Builder.Default
    private Map<String, String> attributes = new HashMap<>();
    
    @Builder.Default
    private List<String> imageUrls = new ArrayList<>();
}
