package com.yearis.e_commerce.controller.product;

import com.yearis.e_commerce.payload.search.SkuSearchResponse;
import com.yearis.e_commerce.payload.sku.ProductSkuRequest;
import com.yearis.e_commerce.payload.sku.ProductSkuResponse;
import com.yearis.e_commerce.payload.sku.ProductSkuUpdateRequest;
import com.yearis.e_commerce.service.product.ProductSkuService;
import com.yearis.e_commerce.service.search.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Product SKU REST API", description = "Seller SKU offers, pricing, inventory, and Meilisearch unified search")
@RestController
@RequestMapping("/api/skus")
@RequiredArgsConstructor
public class ProductSkuController {

    private final ProductSkuService productSkuService;
    private final SearchService searchService;

    @Operation(summary = "Unified SKU Search", description = "Search and filter SKUs via Meilisearch")
    @GetMapping("/search")
    public ResponseEntity<SkuSearchResponse> searchSkus(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "12") int pageSize,
            @RequestParam(required = false) String sortBy) {
        return ResponseEntity.ok(searchService.search(
                keyword, category, brand, minPrice, maxPrice, minRating, inStock, pageNo, pageSize, sortBy
        ));
    }

    @Operation(summary = "Create SKU", description = "Approved seller attaches a SKU offer to an existing catalog variant")
    @PreAuthorize("hasRole('SELLER')")
    @PostMapping
    public ResponseEntity<ProductSkuResponse> createSku(@Valid @RequestBody ProductSkuRequest request) {
        return new ResponseEntity<>(productSkuService.createSku(request), HttpStatus.CREATED);
    }

    @Operation(summary = "Get SKU by ID")
    @GetMapping("/{skuId}")
    public ResponseEntity<ProductSkuResponse> getSkuById(@PathVariable Long skuId) {
        return ResponseEntity.ok(productSkuService.getSkuById(skuId));
    }

    @Operation(summary = "Get Active SKUs for Catalog")
    @GetMapping("/catalog/{catalogId}")
    public ResponseEntity<List<ProductSkuResponse>> getSkusByCatalog(@PathVariable String catalogId) {
        return ResponseEntity.ok(productSkuService.getSkusByCatalog(catalogId));
    }

    @Operation(summary = "Get Active SKUs for Variant (Sorted by Lowest Price)")
    @GetMapping("/catalog/{catalogId}/variant/{variantId}")
    public ResponseEntity<List<ProductSkuResponse>> getSkusByVariant(
            @PathVariable String catalogId,
            @PathVariable String variantId) {
        return ResponseEntity.ok(productSkuService.getSkusByVariant(catalogId, variantId));
    }

    @Operation(summary = "Count Active SKUs for Catalog")
    @GetMapping("/catalog/{catalogId}/count")
    public ResponseEntity<Long> countActiveSkusByCatalog(@PathVariable String catalogId) {
        return ResponseEntity.ok(productSkuService.countActiveSkusByCatalog(catalogId));
    }

    @Operation(summary = "Get Current Seller's SKUs")
    @PreAuthorize("hasRole('SELLER')")
    @GetMapping("/my")
    public ResponseEntity<List<ProductSkuResponse>> getMySkus() {
        return ResponseEntity.ok(productSkuService.getMySkus());
    }

    @Operation(summary = "Count Current Seller's SKUs")
    @PreAuthorize("hasRole('SELLER')")
    @GetMapping("/my/count")
    public ResponseEntity<Long> countMySkus() {
        return ResponseEntity.ok(productSkuService.countMySkus());
    }

    @Operation(summary = "Update SKU")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    @PutMapping("/{skuId}")
    public ResponseEntity<ProductSkuResponse> updateSku(
            @PathVariable Long skuId,
            @Valid @RequestBody ProductSkuUpdateRequest request) {
        return ResponseEntity.ok(productSkuService.updateSku(skuId, request));
    }

    @Operation(summary = "Archive / Delete SKU")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    @DeleteMapping("/{skuId}")
    public ResponseEntity<String> deleteSku(@PathVariable Long skuId) {
        productSkuService.deleteSku(skuId);
        return ResponseEntity.ok("SKU archived successfully.");
    }
}
