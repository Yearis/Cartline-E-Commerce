package com.yearis.e_commerce.controller.review.product;

import com.yearis.e_commerce.payload.review.product.ProductReviewRequest;
import com.yearis.e_commerce.payload.review.product.ProductReviewResponse;
import com.yearis.e_commerce.service.review.product.ProductReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Product Review REST API", description = "Verified SKU reviews and ratings (MongoDB)")
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class ProductReviewController {

    private final ProductReviewService productReviewService;

    @Operation(summary = "Add a Review", description = "Verified purchaser adds a review for a SKU")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/skus/{skuId}/reviews")
    public ResponseEntity<ProductReviewResponse> addReview(
            @Parameter(description = "ID of the SKU") @PathVariable Long skuId,
            @Valid @RequestBody ProductReviewRequest request) {
        return new ResponseEntity<>(productReviewService.reviewSku(skuId, request), HttpStatus.CREATED);
    }

    @Operation(summary = "Get SKU Reviews", description = "Get paginated reviews for a specific SKU")
    @GetMapping("/skus/{skuId}/reviews")
    public ResponseEntity<List<ProductReviewResponse>> getSkuReviews(
            @PathVariable Long skuId,
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(productReviewService.getSkuReviews(skuId, pageNo, pageSize));
    }

    @Operation(summary = "Get Catalog Reviews", description = "Get paginated reviews across all SKUs of a catalog")
    @GetMapping("/catalogs/{catalogId}/reviews")
    public ResponseEntity<List<ProductReviewResponse>> getCatalogReviews(
            @PathVariable String catalogId,
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(productReviewService.getCatalogReviews(catalogId, pageNo, pageSize));
    }

    @Operation(summary = "Get Review by ID")
    @GetMapping("/skus/{skuId}/reviews/{reviewId}")
    public ResponseEntity<ProductReviewResponse> getReviewById(
            @PathVariable Long skuId,
            @PathVariable String reviewId) {
        return ResponseEntity.ok(productReviewService.getSkuReview(skuId, reviewId));
    }

    @Operation(summary = "Update Review")
    @PreAuthorize("hasRole('USER')")
    @PutMapping("/skus/{skuId}/reviews/{reviewId}")
    public ResponseEntity<ProductReviewResponse> updateReview(
            @PathVariable Long skuId,
            @PathVariable String reviewId,
            @Valid @RequestBody ProductReviewRequest request) {
        return ResponseEntity.ok(productReviewService.updateSkuReview(skuId, reviewId, request));
    }

    @Operation(summary = "Delete Review")
    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/skus/{skuId}/reviews/{reviewId}")
    public ResponseEntity<String> deleteReview(
            @PathVariable Long skuId,
            @PathVariable String reviewId) {
        productReviewService.deleteSkuReview(skuId, reviewId);
        return ResponseEntity.ok("Review deleted successfully.");
    }

    @Operation(summary = "Mark as Helpful")
    @PreAuthorize("hasRole('USER')")
    @PutMapping("/skus/{skuId}/reviews/{reviewId}/helpful")
    public ResponseEntity<ProductReviewResponse> markReviewAsHelpful(
            @PathVariable Long skuId,
            @PathVariable String reviewId) {
        return ResponseEntity.ok(productReviewService.markReviewAsHelpful(skuId, reviewId));
    }
}
