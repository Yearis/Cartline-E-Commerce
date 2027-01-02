package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.document.ProductReview;
import com.yearis.e_commerce.entity.SellerReview;
import com.yearis.e_commerce.payload.review.product.ProductReviewRequest;
import com.yearis.e_commerce.payload.review.product.ProductReviewResponse;
import com.yearis.e_commerce.payload.review.seller.SellerReviewRequest;
import com.yearis.e_commerce.payload.review.seller.SellerReviewResponse;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ReviewMapper {

    ProductReviewResponse toProductReviewResponse(ProductReview review);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "skuId", ignore = true)
    @Mapping(target = "catalogId", ignore = true)
    @Mapping(target = "variantId", ignore = true)
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "reviewerName", ignore = true)
    @Mapping(target = "helpfulUserIds", ignore = true)
    @Mapping(target = "helpfulCounter", ignore = true)
    @Mapping(target = "verifiedPurchase", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    ProductReview toProductReviewEntity(ProductReviewRequest request);

    @Mapping(target = "sellerId", source = "seller.id")
    @Mapping(target = "sellerName", source = "seller.storeName")
    SellerReviewResponse toSellerReviewResponse(SellerReview review);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "overallRating", ignore = true)
    @Mapping(target = "seller", ignore = true)
    @Mapping(target = "user", ignore = true)
    SellerReview toSellerReviewEntity(SellerReviewRequest request);

    @AfterMapping
    default void calculateSellerReviewRating(@MappingTarget SellerReview review) {
        review.calculateOverallRating();
    }
}
