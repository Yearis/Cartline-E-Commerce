package com.yearis.e_commerce.payload.review.product;

import lombok.Data;

import java.time.Instant;

@Data
public class ProductReviewResponse {

    private String id;

    private Long skuId;

    private String catalogId;

    private String variantId;

    private String reviewerName;

    private Integer rating;

    private String comment;

    private Long helpfulCounter = 0L;

    private Boolean verifiedPurchase;

    private Instant createdAt;
}
