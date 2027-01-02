package com.yearis.e_commerce.service.product;

import com.yearis.e_commerce.payload.sku.ProductSkuRequest;
import com.yearis.e_commerce.payload.sku.ProductSkuResponse;
import com.yearis.e_commerce.payload.sku.ProductSkuUpdateRequest;

import java.util.List;

public interface ProductSkuService {

    ProductSkuResponse createSku(ProductSkuRequest request);

    ProductSkuResponse getSkuById(Long skuId);

    List<ProductSkuResponse> getSkusByCatalog(String catalogId);

    List<ProductSkuResponse> getSkusByVariant(String catalogId, String variantId);

    List<ProductSkuResponse> getMySkus();

    ProductSkuResponse updateSku(Long skuId, ProductSkuUpdateRequest request);

    void deleteSku(Long skuId);

    long countActiveSkusByCatalog(String catalogId);

    long countMySkus();

    void reduceStock(Long skuId, int quantity);

    void increaseStock(Long skuId, int quantity);

    void archiveAllBySeller(Long sellerId);
}
