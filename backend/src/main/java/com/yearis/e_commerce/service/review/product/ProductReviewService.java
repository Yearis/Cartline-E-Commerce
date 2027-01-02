package com.yearis.e_commerce.service.review.product;

import com.yearis.e_commerce.payload.review.product.ProductReviewRequest;
import com.yearis.e_commerce.payload.review.product.ProductReviewResponse;

import java.util.List;

public interface ProductReviewService {

    ProductReviewResponse reviewSku(Long skuId, ProductReviewRequest reviewRequest);

    ProductReviewResponse markReviewAsHelpful(Long skuId, String reviewId);

    ProductReviewResponse getSkuReview(Long skuId, String reviewId);

    List<ProductReviewResponse> getSkuReviews(Long skuId, int pageNo, int pageSize);

    List<ProductReviewResponse> getCatalogReviews(String catalogId, int pageNo, int pageSize);

    ProductReviewResponse updateSkuReview(Long skuId, String reviewId, ProductReviewRequest reviewRequest);

    void deleteSkuReview(Long skuId, String reviewId);
}
