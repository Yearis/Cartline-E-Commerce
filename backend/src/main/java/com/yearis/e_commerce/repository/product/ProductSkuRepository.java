package com.yearis.e_commerce.repository.product;

import com.yearis.e_commerce.entity.ProductSku;
import com.yearis.e_commerce.enums.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductSkuRepository extends JpaRepository<ProductSku, Long> {

    List<ProductSku> findByCatalogIdAndStatus(String catalogId, ProductStatus status);

    List<ProductSku> findByCatalogIdAndVariantIdAndStatusOrderByPriceAsc(String catalogId, String variantId, ProductStatus status);

    List<ProductSku> findByCatalogId(String catalogId);

    List<ProductSku> findByCatalogIdAndVariantId(String catalogId, String variantId);

    List<ProductSku> findBySellerId(Long sellerId);

    Optional<ProductSku> findBySellerIdAndVariantId(Long sellerId, String variantId);

    boolean existsBySellerIdAndVariantId(Long sellerId, String variantId);

    boolean existsBySkuCode(String skuCode);

    long countByCatalogIdAndStatus(String catalogId, ProductStatus status);

    long countBySellerId(Long sellerId);
}
