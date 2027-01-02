package com.yearis.e_commerce.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkuSearchDocument {

    private Long skuId;

    private String catalogId;

    private String variantId;

    private Long sellerId;

    private String storeName;

    private String skuCode;

    private String name;

    private String brand;

    private List<String> categories;

    private Map<String, String> variantAttributes;

    private String thumbnailUrl;

    private BigDecimal price;

    private BigDecimal discount;

    private BigDecimal discountedPrice;

    private boolean inStock;

    private int shippingDays;

    private long salesCount;

    private Double averageRating;

    private Long version;

    private LocalDateTime updatedAt;
}