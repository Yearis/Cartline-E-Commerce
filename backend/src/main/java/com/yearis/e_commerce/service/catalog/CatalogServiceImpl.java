package com.yearis.e_commerce.service.catalog;

import com.yearis.e_commerce.document.Catalog;
import com.yearis.e_commerce.document.CatalogVariant;
import com.yearis.e_commerce.entity.OutboxEvent;
import com.yearis.e_commerce.entity.ProductSku;
import com.yearis.e_commerce.enums.ProductStatus;
import com.yearis.e_commerce.exception.ProductNotFoundException;
import com.yearis.e_commerce.mapper.CatalogMapper;
import com.yearis.e_commerce.payload.catalog.CatalogRequest;
import com.yearis.e_commerce.payload.catalog.CatalogResponse;
import com.yearis.e_commerce.payload.catalog.CatalogUpdateRequest;
import com.yearis.e_commerce.payload.catalog.CatalogVariantRequest;
import com.yearis.e_commerce.payload.catalog.CatalogVariantUpdateRequest;
import com.yearis.e_commerce.repository.catalog.CatalogRepository;
import com.yearis.e_commerce.repository.outbox.OutboxEventRepository;
import com.yearis.e_commerce.repository.product.ProductSkuRepository;
import com.yearis.e_commerce.service.cloudinary.CloudinaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {

    private static final String CATALOG_FOLDER = "cartline/catalogs";

    private final CatalogRepository catalogRepository;
    private final ProductSkuRepository productSkuRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final CloudinaryService cloudinaryService;
    private final CatalogMapper catalogMapper;


    /*
        * Image Upload Flow (Catalog vs. Variants):
        * 1. User selects catalog and per-variant images in a single frontend form; the browser holds the File objects for local preview.
        
        * 2. On Save, the frontend first calls createCatalog (without variants) to upload main catalog images to
             "cartline/catalogs/{catalogId}/images" and store their Cloudinary URLs in catalog.imageUrls.
        
        * 3. Using the returned catalogId, the frontend then calls addVariant for each variant so each variant's images
             are uploaded separately to "cartline/catalogs/{catalogId}/variants/{variantId}/images" and saved in variant.imageUrls.
    */
    @Override
    @Transactional
    public CatalogResponse createCatalog(CatalogRequest request, List<MultipartFile> images) {
        Catalog catalog = catalogMapper.toEntity(request);

        if (catalog.getVariants() != null) {
            catalog.getVariants().forEach(v -> {
                if (v.getVariantId() == null || v.getVariantId().isBlank()) {
                    v.setVariantId(UUID.randomUUID().toString());
                }
            });
        }

        Catalog saved = catalogRepository.save(catalog);

        if (images != null && !images.isEmpty()) {
            try {
                List<String> uploadedUrls = cloudinaryService.uploadImages(images, catalogFolder(saved.getId()));
                
                if (!uploadedUrls.isEmpty()) {
                    List<String> combined = new ArrayList<>(saved.getImageUrls() != null ? saved.getImageUrls() : List.of());
                    
                    combined.addAll(uploadedUrls);
                    saved.setImageUrls(combined);
                    saved = catalogRepository.save(saved);
                }
            } catch (RuntimeException e) {
                catalogRepository.deleteById(saved.getId());
                throw e;
            }
        }

        return catalogMapper.toResponse(saved);
    }

    @Override
    public CatalogResponse getCatalogById(String catalogId) {
        Catalog catalog = findCatalogOrThrow(catalogId);

        return catalogMapper.toResponse(catalog);
    }

    @Override
    public List<CatalogResponse> getAllCatalogs(int pageNo, int pageSize) {
        Pageable pageable = PageRequest.of(pageNo, pageSize);

        Page<Catalog> page = catalogRepository.findAll(pageable);

        return page.getContent().stream()
                .map(catalogMapper::toResponse)
                .toList();
    }

    @Override
    public List<CatalogResponse> searchCatalogs(String keyword, int pageNo, int pageSize) {
        Pageable pageable = PageRequest.of(pageNo, pageSize);
        
        Page<Catalog> page = catalogRepository
                .findByNameContainingIgnoreCaseOrBrandContainingIgnoreCase(keyword, keyword, pageable);

        return page.getContent().stream()
                .map(catalogMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CatalogResponse updateCatalog(String catalogId, CatalogUpdateRequest request, List<MultipartFile> newImages) {
        Catalog catalog = findCatalogOrThrow(catalogId);

        List<String> updatedImages = mergeImages(
                catalog.getImageUrls(),
                request.getImageUrls(),
                newImages,
                catalogFolder(catalogId)
        );

        catalogMapper.updateEntityFromRequest(request, catalog);
        catalog.setImageUrls(updatedImages);

        Catalog saved = catalogRepository.save(catalog);
        writeOutboxEvent("CATALOG", saved.getId(), "CATALOG_UPDATED");
        return catalogMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteCatalog(String catalogId) {
        Catalog catalog = findCatalogOrThrow(catalogId);

        List<String> allImages = new ArrayList<>();
        
        if (catalog.getImageUrls() != null) {
            allImages.addAll(catalog.getImageUrls());
        }
        
        if (catalog.getVariants() != null) {
            catalog.getVariants().stream()
                    .filter(v -> v.getImageUrls() != null)
                    .forEach(v -> allImages.addAll(v.getImageUrls()));
        }
        cloudinaryService.deleteImages(allImages);

        List<ProductSku> linkedSkus = productSkuRepository.findByCatalogId(catalogId);
        if (!linkedSkus.isEmpty()) {
            linkedSkus.forEach(sku -> sku.setStatus(ProductStatus.ARCHIVED));
            productSkuRepository.saveAll(linkedSkus);
        }

        // send notif event to notify affected sellers

        catalogRepository.delete(catalog);
        writeOutboxEvent("CATALOG", catalogId, "CATALOG_DELETED");
    }

    @Override
    @Transactional
    public CatalogResponse addVariant(String catalogId, CatalogVariantRequest request, List<MultipartFile> images) {
        Catalog catalog = findCatalogOrThrow(catalogId);

        CatalogVariant variant = catalogMapper.toVariantEntity(request);
        
        if (variant.getVariantId() == null || variant.getVariantId().isBlank()) {
            variant.setVariantId(UUID.randomUUID().toString());
        }

        List<String> uploaded = cloudinaryService.uploadImages(images, variantFolder(catalogId, variant.getVariantId()));
        
        if (!uploaded.isEmpty()) {
            List<String> combined = new ArrayList<>(variant.getImageUrls() != null ? variant.getImageUrls() : List.of());
            combined.addAll(uploaded);
            variant.setImageUrls(combined);
        }

        catalog.getVariants().add(variant);
        Catalog saved = catalogRepository.save(catalog);
        return catalogMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public CatalogResponse updateVariant(String catalogId, String variantId, CatalogVariantUpdateRequest request, List<MultipartFile> newImages) {
        Catalog catalog = findCatalogOrThrow(catalogId);

        CatalogVariant variant = findVariantOrThrow(catalog, variantId);

        List<String> updatedImages = mergeImages(
                variant.getImageUrls(),
                request.getImageUrls(),
                newImages,
                variantFolder(catalogId, variantId)
        );

        catalogMapper.updateVariantFromRequest(request, variant);
        variant.setImageUrls(updatedImages);

        Catalog saved = catalogRepository.save(catalog);

        writeOutboxEvent("CATALOG", saved.getId(), "CATALOG_UPDATED");

        return catalogMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public CatalogResponse deleteVariant(String catalogId, String variantId) {
        Catalog catalog = findCatalogOrThrow(catalogId);
        CatalogVariant variant = findVariantOrThrow(catalog, variantId);

        cloudinaryService.deleteImages(variant.getImageUrls());
        catalog.getVariants().remove(variant);
        Catalog saved = catalogRepository.save(catalog);

        List<ProductSku> linkedSkus = productSkuRepository.findByCatalogIdAndVariantId(catalogId, variantId);
        
        if (!linkedSkus.isEmpty()) {
            linkedSkus.forEach(sku -> sku.setStatus(ProductStatus.ARCHIVED));
            productSkuRepository.saveAll(linkedSkus);
            linkedSkus.forEach(sku -> writeOutboxEvent("SKU", String.valueOf(sku.getId()), "SKU_DELETED"));
        }

        // send notif event to notify affected sellers

        return catalogMapper.toResponse(saved);
    }

    /*
        so in frontend in image sections we see each image has a small x at top right 
        when a user deletes that image our image list in request removes that url and 
        when he adds it its stored in a seperate file to add now our fn goes through it 
        uploads the new ones and the ones missing are deleted from cloudinary
        and rest stay as it is
     */
    private List<String> mergeImages(
            List<String> existingUrls,
            List<String> keptUrls,
            List<MultipartFile> newImages,
            String folder
    ) {
        List<String> current = existingUrls != null ? new ArrayList<>(existingUrls) : new ArrayList<>();

        if (keptUrls != null) {
            List<String> deletedUrls = current.stream()
                    .filter(url -> !keptUrls.contains(url))
                    .toList();
            cloudinaryService.deleteImages(deletedUrls);
            current = new ArrayList<>(keptUrls);
        }

        List<String> uploaded = cloudinaryService.uploadImages(newImages, folder);
        current.addAll(uploaded);
        return current;
    }

    private String catalogFolder(String catalogId) {
        return CATALOG_FOLDER + "/" + catalogId + "/images";
    }

    private String variantFolder(String catalogId, String variantId) {
        return CATALOG_FOLDER + "/" + catalogId + "/variants/" + variantId + "/images";
    }

    private Catalog findCatalogOrThrow(String catalogId) {
        return catalogRepository.findById(catalogId)
                .orElseThrow(() -> new ProductNotFoundException("Catalog not found with id: " + catalogId));
    }

    private CatalogVariant findVariantOrThrow(Catalog catalog, String variantId) {
        return catalog.getVariants().stream()
                .filter(v -> v.getVariantId().equals(variantId))
                .findFirst()
                .orElseThrow(() -> new ProductNotFoundException("Variant not found with id: " + variantId));
    }

    private void writeOutboxEvent(String aggregateType, String aggregateId, String eventType) {
        OutboxEvent event = new OutboxEvent();
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        outboxEventRepository.save(event);
    }
}
