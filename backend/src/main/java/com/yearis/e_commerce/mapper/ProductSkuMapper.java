package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.entity.ProductSku;
import com.yearis.e_commerce.payload.sku.ProductSkuRequest;
import com.yearis.e_commerce.payload.sku.ProductSkuResponse;
import com.yearis.e_commerce.payload.sku.ProductSkuUpdateRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Mapper(
        componentModel = "spring",
        uses = { SellerMapper.class },
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface ProductSkuMapper {

    default BigDecimal calculateDiscountedPrice(ProductSku sku) {
        if (sku.getPrice() == null) {
            return null;
        }
        if (sku.getDiscount() != null && sku.getDiscount().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discountAmount = sku.getPrice()
                    .multiply(sku.getDiscount())
                    .divide(new BigDecimal("100"), RoundingMode.HALF_UP);
            return sku.getPrice().subtract(discountAmount);
        }
        return sku.getPrice();
    }

    @Mapping(target = "discountedPrice", expression = "java(calculateDiscountedPrice(sku))")
    ProductSkuResponse toResponse(ProductSku sku);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "seller", ignore = true)
    ProductSku toEntity(ProductSkuRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "catalogId", ignore = true)
    @Mapping(target = "variantId", ignore = true)
    @Mapping(target = "skuCode", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "seller", ignore = true)
    void updateEntityFromRequest(ProductSkuUpdateRequest request, @MappingTarget ProductSku sku);
}
