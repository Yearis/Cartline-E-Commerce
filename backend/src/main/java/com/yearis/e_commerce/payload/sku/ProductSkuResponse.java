package com.yearis.e_commerce.payload.sku;

import com.yearis.e_commerce.enums.ProductStatus;
import com.yearis.e_commerce.payload.seller.SellerInfo;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductSkuResponse {

    private Long id;

    private String catalogId;

    private String variantId;

    private String skuCode;

    private BigDecimal price;

    private BigDecimal discount;

    private BigDecimal discountedPrice;

    private int inventory;

    private int shippingDays;

    private ProductStatus status;

    private SellerInfo seller;

    private LocalDateTime updatedAt;
}
