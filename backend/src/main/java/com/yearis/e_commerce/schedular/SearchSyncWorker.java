package com.yearis.e_commerce.schedular;

import com.yearis.e_commerce.document.Catalog;
import com.yearis.e_commerce.document.CatalogVariant;
import com.yearis.e_commerce.document.SkuSearchDocument;
import com.yearis.e_commerce.entity.OutboxEvent;
import com.yearis.e_commerce.entity.ProductSku;
import com.yearis.e_commerce.enums.ProductStatus;
import com.yearis.e_commerce.repository.catalog.CatalogRepository;
import com.yearis.e_commerce.repository.outbox.OutboxEventRepository;
import com.yearis.e_commerce.repository.product.ProductSkuRepository;
import com.yearis.e_commerce.service.search.SearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class SearchSyncWorker {

    private static final int BATCH_SIZE = 50;
    private static final int RECONCILE_BATCH_SIZE = 500;

    private final OutboxEventRepository outboxEventRepository;
    private final ProductSkuRepository productSkuRepository;
    private final CatalogRepository catalogRepository;
    private final SearchService searchService;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void syncOutboxEvents() {

        List<OutboxEvent> events = outboxEventRepository.findAllByOrderByIdAsc(PageRequest.of(0, BATCH_SIZE));
        
        if (events.isEmpty()) {
            return;
        }

        Set<Long> skuIdsToUpsert = new LinkedHashSet<>();
        Set<Long> skuIdsToDelete = new LinkedHashSet<>();

        for (OutboxEvent event : events) {
            if ("SKU".equals(event.getAggregateType())) {
                Long skuId = Long.valueOf(event.getAggregateId());

                if ("SKU_DELETED".equals(event.getEventType())) {
                    skuIdsToDelete.add(skuId);
                    skuIdsToUpsert.remove(skuId);
                } else {
                    skuIdsToUpsert.add(skuId);
                    skuIdsToDelete.remove(skuId);
                }
            } else if ("CATALOG".equals(event.getAggregateType())) {
                List<ProductSku> catalogSkus = productSkuRepository.findByCatalogId(event.getAggregateId());
                
                if ("CATALOG_DELETED".equals(event.getEventType())) {
                    catalogSkus.forEach(s -> {
                        skuIdsToDelete.add(s.getId());
                        skuIdsToUpsert.remove(s.getId());
                    });
                } else {
                    catalogSkus.forEach(s -> {
                        skuIdsToUpsert.add(s.getId());
                        skuIdsToDelete.remove(s.getId());
                    });
                }
            }
        }

        try {
            if (!skuIdsToUpsert.isEmpty()) {
                List<ProductSku> skus = productSkuRepository.findAllById(skuIdsToUpsert);
                List<SkuSearchDocument> docsToUpsert = buildDocumentsForActiveSkus(skus, skuIdsToDelete);
                searchService.upsertSkus(docsToUpsert);
            }

            if (!skuIdsToDelete.isEmpty()) {
                searchService.deleteSkus(new ArrayList<>(skuIdsToDelete));
            }

            List<Long> processedIds = events.stream().map(OutboxEvent::getId).toList();
            outboxEventRepository.deleteAllByIdInBatch(processedIds);
            log.debug("Synced {} outbox events to Meilisearch", processedIds.size());
        } catch (Exception e) {
            log.error("Failed to sync outbox events to Meilisearch (will retry): {}", e.getMessage());
        }
    }

    @Scheduled(cron = "@hourly")
    @Transactional(readOnly = true)
    public void reconcileCatalogSearchIndex() {
        int page = 0;
        Page<ProductSku> skuPage;
        do {
            skuPage = productSkuRepository.findAll(PageRequest.of(page, RECONCILE_BATCH_SIZE));
            List<SkuSearchDocument> docs = buildDocumentsForActiveSkus(skuPage.getContent(), null);
            if (!docs.isEmpty()) {
                try {
                    searchService.upsertSkus(docs);
                } catch (Exception e) {
                    log.error("Reconciliation batch {} failed: {}", page, e.getMessage());
                }
            }
            page++;
        } while (skuPage.hasNext());
    }

    private List<SkuSearchDocument> buildDocumentsForActiveSkus(List<ProductSku> skus, Set<Long> skuIdsToDelete) {
        if (skus.isEmpty()) {
            return Collections.emptyList();
        }

        Set<String> catalogIds = skus.stream()
                .map(ProductSku::getCatalogId)
                .collect(Collectors.toSet());

        Map<String, Catalog> catalogMap = catalogRepository.findAllById(catalogIds).stream()
                .collect(Collectors.toMap(Catalog::getId, Function.identity()));

        List<SkuSearchDocument> docs = new ArrayList<>();
        for (ProductSku sku : skus) {
            Catalog catalog = catalogMap.get(sku.getCatalogId());
            if (catalog == null || sku.getStatus() != ProductStatus.ACTIVE) {
                if (skuIdsToDelete != null) {
                    skuIdsToDelete.add(sku.getId());
                }
                continue;
            }
            docs.add(buildSearchDocument(sku, catalog));
        }
        return docs;
    }

    private SkuSearchDocument buildSearchDocument(ProductSku sku, Catalog catalog) {
        CatalogVariant variant = catalog.getVariants().stream()
                .filter(v -> v.getVariantId().equals(sku.getVariantId()))
                .findFirst()
                .orElse(null);

        String thumbnailUrl = null;
        if (variant != null && variant.getImageUrls() != null && !variant.getImageUrls().isEmpty()) {
            thumbnailUrl = variant.getImageUrls().get(0);
        } else if (catalog.getImageUrls() != null && !catalog.getImageUrls().isEmpty()) {
            thumbnailUrl = catalog.getImageUrls().get(0);
        }

        return SkuSearchDocument.builder()
                .skuId(sku.getId())
                .catalogId(catalog.getId())
                .variantId(sku.getVariantId())
                .sellerId(sku.getSeller().getId())
                .storeName(sku.getSeller().getStoreName())
                .skuCode(sku.getSkuCode())
                .name(catalog.getName())
                .brand(catalog.getBrand())
                .categories(catalog.getCategories())
                .variantAttributes(variant != null ? variant.getAttributes() : Collections.emptyMap())
                .thumbnailUrl(thumbnailUrl)
                .price(sku.getPrice())
                .discount(sku.getDiscount())
                .discountedPrice(calculateDiscountedPrice(sku.getPrice(), sku.getDiscount()))
                .inStock(sku.getInventory() > 0)
                .shippingDays(sku.getShippingDays())
                .salesCount(sku.getSalesCount())
                .averageRating(calculateCombinedRating(catalog.getAverageRating(), sku.getSeller().getAverageRating()))
                .version(sku.getVersion())
                .updatedAt(sku.getUpdatedAt())
                .build();
    }

    private Double calculateCombinedRating(Double catalogRating, Double sellerRating) {
        double c = catalogRating != null ? catalogRating : 0.0;
        double s = sellerRating != null ? sellerRating : 0.0;
        if (c > 0 && s > 0) {
            return Math.round((c * 0.70 + s * 0.30) * 100.0) / 100.0;
        }
        return c > 0 ? c : s;
    }

    private BigDecimal calculateDiscountedPrice(BigDecimal price, BigDecimal discount) {
        if (discount != null && discount.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discountAmount = price.multiply(discount)
                    .divide(new BigDecimal("100"), RoundingMode.HALF_UP);
            return price.subtract(discountAmount);
        }
        return price;
    }
}