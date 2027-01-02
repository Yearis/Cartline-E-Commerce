package com.yearis.e_commerce.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Document(collection = "product_reviews")
@CompoundIndex(name = "uk_user_sku_review", def = "{'userId': 1, 'skuId': 1}", unique = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductReview {

    @Id
    private String id;

    @Indexed
    private Long skuId;

    @Indexed
    private String catalogId;

    private String variantId;

    @Indexed
    private Long userId;

    private String reviewerName;

    private Integer rating;

    private String comment;

    @Builder.Default
    private Set<Long> helpfulUserIds = new HashSet<>();

    @Builder.Default
    private Long helpfulCounter = 0L;

    @Builder.Default
    private Boolean verifiedPurchase = false;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
