package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.entity.ProductReview;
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

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    ProductReviewResponse toProductReviewResponse(ProductReview review);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "helpfulUserIds", ignore = true)
    @Mapping(target = "helpfulCounter", ignore = true)
    @Mapping(target = "verifiedPurchase", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "user", ignore = true)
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
