package com.yearis.e_commerce.service.search;

import com.yearis.e_commerce.document.SkuSearchDocument;
import com.yearis.e_commerce.payload.search.SkuSearchResponse;

import java.math.BigDecimal;
import java.util.List;

public interface SearchService {

    void upsertSkus(List<SkuSearchDocument> docs);

    void deleteSkus(List<Long> skuIds);

    SkuSearchResponse search(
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
    );
}