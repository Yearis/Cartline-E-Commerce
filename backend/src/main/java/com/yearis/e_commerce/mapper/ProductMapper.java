package com.yearis.e_commerce.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

import com.yearis.e_commerce.entity.Product;
import com.yearis.e_commerce.payload.product.ProductRequest;
import com.yearis.e_commerce.payload.product.ProductResponse;
import com.yearis.e_commerce.payload.product.ProductResponseSummary;

@Mapper(componentModel = "spring", uses = {CategoryMapper.class, SellerMapper.class}, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface ProductMapper {

    // used for calc
    default BigDecimal calculateDiscountedPrice(Product product) {
        if (product.getDiscount() != null && product.getDiscount().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discountAmount = product.getPrice()
                    .multiply(product.getDiscount())
                    .divide(new BigDecimal("100"), RoundingMode.HALF_UP);
            return product.getPrice().subtract(discountAmount);
        }
        return product.getPrice();
    }

    @Mapping(target = "category", source = "categories")
    @Mapping(target = "discountedPrice", expression = "java(calculateDiscountedPrice(product))")
    ProductResponse toResponse(Product product);

    @Mapping(target = "discountedPrice", expression = "java(calculateDiscountedPrice(product))")
    ProductResponseSummary toSummary(Product product);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "averageRating", ignore = true)
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "seller", ignore = true)
    @Mapping(target = "reviews", ignore = true)
    Product toEntity(ProductRequest request);
}
