package com.yearis.e_commerce.service.review.product;

import com.yearis.e_commerce.document.Catalog;
import com.yearis.e_commerce.document.ProductReview;
import com.yearis.e_commerce.entity.OutboxEvent;
import com.yearis.e_commerce.entity.ProductSku;
import com.yearis.e_commerce.entity.User;
import com.yearis.e_commerce.exception.ActionNotAllowedException;
import com.yearis.e_commerce.exception.ProductNotFoundException;
import com.yearis.e_commerce.exception.ResourceAlreadyExistsException;
import com.yearis.e_commerce.exception.ReviewNotFoundException;
import com.yearis.e_commerce.mapper.ReviewMapper;
import com.yearis.e_commerce.payload.review.product.ProductReviewRequest;
import com.yearis.e_commerce.payload.review.product.ProductReviewResponse;
import com.yearis.e_commerce.repository.catalog.CatalogRepository;
import com.yearis.e_commerce.repository.order.OrderRepository;
import com.yearis.e_commerce.repository.outbox.OutboxEventRepository;
import com.yearis.e_commerce.repository.product.ProductSkuRepository;
import com.yearis.e_commerce.repository.review.product.ProductReviewRepository;
import com.yearis.e_commerce.security.Utils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductReviewServiceImpl implements ProductReviewService {

    private final ProductSkuRepository productSkuRepository;
    private final CatalogRepository catalogRepository;
    private final ProductReviewRepository productReviewRepository;
    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ReviewMapper reviewMapper;
    private final Utils utils;

    @Override
    @Transactional
    public ProductReviewResponse reviewSku(Long skuId, ProductReviewRequest reviewRequest) {
        User currentUser = utils.currentUser();

        ProductSku sku = productSkuRepository.findById(skuId)
                .orElseThrow(() -> new ProductNotFoundException("SKU not found with id: " + skuId));

        if (!orderRepository.existsByUserIdAndSkuId(currentUser.getId(), skuId)) {
            throw new ActionNotAllowedException("Only verified purchasers can review this SKU.");
        }

        if (productReviewRepository.existsByUserIdAndSkuId(currentUser.getId(), skuId)) {
            throw new ResourceAlreadyExistsException("Review already exists for this SKU.");
        }

        ProductReview review = reviewMapper.toProductReviewEntity(reviewRequest);
        review.setSkuId(skuId);
        review.setCatalogId(sku.getCatalogId());
        review.setVariantId(sku.getVariantId());
        review.setUserId(currentUser.getId());
        review.setReviewerName(currentUser.getFirstName() + " " + currentUser.getLastName());
        review.setVerifiedPurchase(true);

        ProductReview savedReview = productReviewRepository.save(review);
        recalculateCatalogRating(sku.getCatalogId());

        return reviewMapper.toProductReviewResponse(savedReview);
    }

    @Override
    public ProductReviewResponse markReviewAsHelpful(Long skuId, String reviewId) {
        User currentUser = utils.currentUser();

        ProductReview review = productReviewRepository.findByIdAndSkuId(reviewId, skuId)
                .orElseThrow(() -> new ReviewNotFoundException("Review not found"));

        Set<Long> helpfulUsers = review.getHelpfulUserIds();
        if (helpfulUsers.contains(currentUser.getId())) {
            helpfulUsers.remove(currentUser.getId());
        } else {
            helpfulUsers.add(currentUser.getId());
        }
        review.setHelpfulCounter((long) helpfulUsers.size());

        ProductReview savedReview = productReviewRepository.save(review);
        return reviewMapper.toProductReviewResponse(savedReview);
    }

    @Override
    public ProductReviewResponse getSkuReview(Long skuId, String reviewId) {
        ProductReview review = productReviewRepository.findByIdAndSkuId(reviewId, skuId)
                .orElseThrow(() -> new ReviewNotFoundException("Review not found"));
        return reviewMapper.toProductReviewResponse(review);
    }

    @Override
    public List<ProductReviewResponse> getSkuReviews(Long skuId, int pageNo, int pageSize) {
        Pageable pageable = PageRequest.of(pageNo, pageSize, Sort.by("helpfulCounter", "rating").descending());
        Page<ProductReview> reviewPage = productReviewRepository.findBySkuId(skuId, pageable);
        return reviewPage.getContent().stream()
                .map(reviewMapper::toProductReviewResponse)
                .toList();
    }

    @Override
    public List<ProductReviewResponse> getCatalogReviews(String catalogId, int pageNo, int pageSize) {
        Pageable pageable = PageRequest.of(pageNo, pageSize, Sort.by("helpfulCounter", "rating").descending());
        Page<ProductReview> reviewPage = productReviewRepository.findByCatalogId(catalogId, pageable);
        return reviewPage.getContent().stream()
                .map(reviewMapper::toProductReviewResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductReviewResponse updateSkuReview(Long skuId, String reviewId, ProductReviewRequest reviewRequest) {
        User currentUser = utils.currentUser();

        ProductReview review = productReviewRepository.findByIdAndSkuId(reviewId, skuId)
                .orElseThrow(() -> new ReviewNotFoundException("Review not found"));

        if (!review.getUserId().equals(currentUser.getId())) {
            throw new ActionNotAllowedException("You are not authorized to update this review");
        }

        if (reviewRequest.getRating() != null) {
            review.setRating(reviewRequest.getRating());
        }
        if (reviewRequest.getComment() != null) {
            review.setComment(reviewRequest.getComment());
        }

        ProductReview saved = productReviewRepository.save(review);
        recalculateCatalogRating(review.getCatalogId());

        return reviewMapper.toProductReviewResponse(saved);
    }

    @Override
    @Transactional
    public void deleteSkuReview(Long skuId, String reviewId) {
        User currentUser = utils.currentUser();

        ProductReview review = productReviewRepository.findByIdAndSkuId(reviewId, skuId)
                .orElseThrow(() -> new ReviewNotFoundException("Review not found"));

        if (!review.getUserId().equals(currentUser.getId())) {
            throw new ActionNotAllowedException("You are not authorized to delete this review");
        }

        String catalogId = review.getCatalogId();
        productReviewRepository.delete(review);
        recalculateCatalogRating(catalogId);
    }

    private void recalculateCatalogRating(String catalogId) {
        Catalog catalog = catalogRepository.findById(catalogId).orElse(null);
        if (catalog == null) {
            return;
        }

        List<ProductReview> reviews = productReviewRepository.findByCatalogId(catalogId);
        if (reviews.isEmpty()) {
            catalog.setAverageRating(0.0);
            catalog.setReviewCount(0L);
        } else {
            double weightedSum = 0.0;
            double totalWeight = 0.0;
            for (ProductReview r : reviews) {
                double weight = Boolean.TRUE.equals(r.getVerifiedPurchase()) ? 1.5 : 1.0;
                weightedSum += r.getRating() * weight;
                totalWeight += weight;
            }
            double avg = Math.round((weightedSum / totalWeight) * 100.0) / 100.0;
            catalog.setAverageRating(avg);
            catalog.setReviewCount((long) reviews.size());
        }

        catalogRepository.save(catalog);

        OutboxEvent event = new OutboxEvent();
        event.setAggregateType("CATALOG");
        event.setAggregateId(catalogId);
        event.setEventType("CATALOG_UPDATED");
        outboxEventRepository.save(event);
    }
}
