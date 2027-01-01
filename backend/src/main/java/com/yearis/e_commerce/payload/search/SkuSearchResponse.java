package com.yearis.e_commerce.payload.search;

import com.yearis.e_commerce.document.SkuSearchDocument;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkuSearchResponse {
    private List<SkuSearchDocument> hits;
    private int totalHits;
    private int pageNo;
    private int pageSize;
    private Map<String, Map<String, Integer>> facetDistribution;
}