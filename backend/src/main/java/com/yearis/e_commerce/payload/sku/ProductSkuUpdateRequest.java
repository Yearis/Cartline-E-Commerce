package com.yearis.e_commerce.payload.sku;

import com.yearis.e_commerce.enums.ProductStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductSkuUpdateRequest {

    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    private BigDecimal price;

    @DecimalMin(value = "0.00", message = "Discount cannot be negative")
    @DecimalMax(value = "100.00", message = "Discount cannot exceed 100%")
    private BigDecimal discount;

    @Min(value = 0, message = "Inventory cannot be negative")
    private Integer inventory;

    @Min(value = 1, message = "Shipping days must be at least 1")
    private Integer shippingDays;

    private ProductStatus status;
}
