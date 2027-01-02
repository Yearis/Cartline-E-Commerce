package com.yearis.e_commerce.service.search;

import com.meilisearch.sdk.Client;
import com.meilisearch.sdk.Index;
import com.meilisearch.sdk.SearchRequest;
import com.meilisearch.sdk.exceptions.MeilisearchException;
import com.meilisearch.sdk.model.SearchResult;
import com.yearis.e_commerce.document.SkuSearchDocument;
import com.yearis.e_commerce.payload.search.SkuSearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private static final String SKUS_INDEX = "skus";

    private final Client meilisearchClient;
    private final JsonMapper jsonMapper;

    @Override
    public void upsertSkus(List<SkuSearchDocument> docs) {
        if (docs == null || docs.isEmpty()) return;

        try {
            Index index = meilisearchClient.index(SKUS_INDEX);

            index.addDocuments(jsonMapper.writeValueAsString(docs), "skuId");
        } catch (MeilisearchException e) {
            throw new RuntimeException("Failed to upsert SKUs to Meilisearch: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void deleteSkus(List<Long> skuIds) {
        if (skuIds == null || skuIds.isEmpty()) return;

        try {
            Index index = meilisearchClient.index(SKUS_INDEX);

            List<String> ids = skuIds.stream().map(String::valueOf).toList();

            index.deleteDocuments(ids); // or deleteDocumentsByFilter("skuId IN [" + String.join(",", ids) + "]")
        } catch (MeilisearchException e) {
            throw new RuntimeException("Failed to delete SKUs from Meilisearch: " + e.getMessage(), e);
        }
    }

    @Override
    public SkuSearchResponse search(
            String keyword,
            String category,
            String brand,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Double minRating,
            Boolean inStock,
            int pageNo,
            int pageSize,
            String sortBy
    ) {
        Index index = meilisearchClient.index(SKUS_INDEX);

        List<String> filters = new ArrayList<>();

        if (category != null && !category.isBlank()) {
            filters.add("categories = \"" + escape(category) + "\"");
        }

        if (brand != null && !brand.isBlank()) {
            filters.add("brand = \"" + escape(brand) + "\"");
        }

        if (minPrice != null) {
            filters.add("discountedPrice >= " + minPrice);
        }

        if (maxPrice != null) {
            filters.add("discountedPrice <= " + maxPrice);
        }

        if (minRating != null) {
            filters.add("averageRating >= " + minRating);
        }

        if (inStock != null) {
            filters.add("inStock = " + inStock);
        }

        String[] sort = resolveSort(sortBy);

        SearchRequest request = SearchRequest.builder()
                .q(keyword != null ? keyword : "")
                .filter(filters.toArray(new String[0]))
                .facets(new String[]{"brand", "categories", "inStock"})
                .sort(sort)
                .offset(pageNo * pageSize)
                .limit(pageSize)
                .build();

        SearchResult result;
        
        try {
            result = (SearchResult) index.search(request);
        } catch (MeilisearchException e) {
            throw new RuntimeException("Failed to search SKUs in Meilisearch: " + e.getMessage(), e);
        }

        List<SkuSearchDocument> hits = result.getHits().stream()
                .map(hit -> jsonMapper.convertValue(hit, SkuSearchDocument.class))
                .toList();

        Map<String, Map<String, Integer>> facets = result.getFacetDistribution() != null
                ? jsonMapper.convertValue(result.getFacetDistribution(), new TypeReference<>() {})
                : null;

        return SkuSearchResponse.builder()
                .hits(hits)
                .totalHits(result.getEstimatedTotalHits())
                .pageNo(pageNo)
                .pageSize(pageSize)
                .facetDistribution(facets)
                .build();
    }

    private String[] resolveSort(String sortBy) {
        if (sortBy == null) return null;
        return switch (sortBy) {
            case "price_asc" -> new String[]{"discountedPrice:asc"};
            case "price_desc" -> new String[]{"discountedPrice:desc"};
            case "rating" -> new String[]{"averageRating:desc"};
            case "best_selling" -> new String[]{"salesCount:desc"};
            case "newest" -> new String[]{"updatedAt:desc"};
            default -> null;
        };
    }

    private String escape(String value) {
        return value.replace("\"", "\\\"");
    }
}