package com.yearis.e_commerce.payload.sku;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductSkuRequest {

    @NotBlank(message = "Catalog ID is required")
    private String catalogId;

    @NotBlank(message = "Variant ID is required")
    private String variantId;

    @NotBlank(message = "SKU code is required")
    private String skuCode;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    private BigDecimal price;

    @DecimalMin(value = "0.00", message = "Discount cannot be negative")
    @DecimalMax(value = "100.00", message = "Discount cannot exceed 100%")
    private BigDecimal discount;

    @Min(value = 0, message = "Inventory cannot be negative")
    private int inventory;

    @Min(value = 1, message = "Shipping days must be at least 1")
    private int shippingDays = 3;
}
