package com.yearis.e_commerce.repository.review.product;

import com.yearis.e_commerce.document.ProductReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductReviewRepository extends MongoRepository<ProductReview, String> {

    boolean existsByUserIdAndSkuId(Long userId, Long skuId);

    Optional<ProductReview> findByIdAndSkuId(String reviewId, Long skuId);

    Page<ProductReview> findBySkuId(Long skuId, Pageable pageable);

    Page<ProductReview> findByCatalogId(String catalogId, Pageable pageable);

    List<ProductReview> findByCatalogId(String catalogId);
}
