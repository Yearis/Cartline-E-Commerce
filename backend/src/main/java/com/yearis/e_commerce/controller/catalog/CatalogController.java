package com.yearis.e_commerce.controller.catalog;

import com.yearis.e_commerce.payload.catalog.CatalogRequest;
import com.yearis.e_commerce.payload.catalog.CatalogResponse;
import com.yearis.e_commerce.payload.catalog.CatalogUpdateRequest;
import com.yearis.e_commerce.payload.catalog.CatalogVariantRequest;
import com.yearis.e_commerce.payload.catalog.CatalogVariantUpdateRequest;
import com.yearis.e_commerce.service.catalog.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "Catalog REST API", description = "Canonical product catalog templates and variants (MongoDB)")
@RestController
@RequestMapping("/api/catalogs")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    @Operation(summary = "Create Catalog", description = "Admin creates a canonical product catalog with optional images")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CatalogResponse> createCatalog(
            @RequestPart("catalog") @Valid CatalogRequest request,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return new ResponseEntity<>(catalogService.createCatalog(request, images), HttpStatus.CREATED);
    }

    @Operation(summary = "Get Catalog by ID")
    @GetMapping("/{catalogId}")
    public ResponseEntity<CatalogResponse> getCatalogById(@PathVariable String catalogId) {
        return ResponseEntity.ok(catalogService.getCatalogById(catalogId));
    }

    @Operation(summary = "Get All Catalogs")
    @GetMapping
    public ResponseEntity<List<CatalogResponse>> getAllCatalogs(
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(catalogService.getAllCatalogs(pageNo, pageSize));
    }

    @Operation(summary = "Search Catalog Templates")
    @GetMapping("/search")
    public ResponseEntity<List<CatalogResponse>> searchCatalogs(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(catalogService.searchCatalogs(keyword, pageNo, pageSize));
    }

    @Operation(summary = "Update Catalog", description = "Admin updates catalog fields/images and triggers search sync")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(value = "/{catalogId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CatalogResponse> updateCatalog(
            @PathVariable String catalogId,
            @RequestPart("catalog") @Valid CatalogUpdateRequest request,
            @RequestPart(value = "images", required = false) List<MultipartFile> newImages) {
        return ResponseEntity.ok(catalogService.updateCatalog(catalogId, request, newImages));
    }

    @Operation(summary = "Delete Catalog", description = "Admin deletes catalog, archives linked SKUs, and cleans up Cloudinary")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{catalogId}")
    public ResponseEntity<String> deleteCatalog(@PathVariable String catalogId) {
        catalogService.deleteCatalog(catalogId);
        return ResponseEntity.ok("Catalog deleted successfully.");
    }

    @Operation(summary = "Add Variant to Catalog")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/{catalogId}/variants", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CatalogResponse> addVariant(
            @PathVariable String catalogId,
            @RequestPart("variant") @Valid CatalogVariantRequest request,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return new ResponseEntity<>(catalogService.addVariant(catalogId, request, images), HttpStatus.CREATED);
    }

    @Operation(summary = "Update Variant in Catalog")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(value = "/{catalogId}/variants/{variantId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CatalogResponse> updateVariant(
            @PathVariable String catalogId,
            @PathVariable String variantId,
            @RequestPart("variant") @Valid CatalogVariantUpdateRequest request,
            @RequestPart(value = "images", required = false) List<MultipartFile> newImages) {
        return ResponseEntity.ok(catalogService.updateVariant(catalogId, variantId, request, newImages));
    }

    @Operation(summary = "Delete Variant from Catalog")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{catalogId}/variants/{variantId}")
    public ResponseEntity<CatalogResponse> deleteVariant(
            @PathVariable String catalogId,
            @PathVariable String variantId) {
        return ResponseEntity.ok(catalogService.deleteVariant(catalogId, variantId));
    }
}
