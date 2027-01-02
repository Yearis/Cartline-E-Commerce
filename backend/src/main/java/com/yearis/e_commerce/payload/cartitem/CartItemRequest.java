package com.yearis.e_commerce.payload.cartitem;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CartItemRequest {

    @NotNull(message = "SKU ID is required")
    private Long skuId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;
}
