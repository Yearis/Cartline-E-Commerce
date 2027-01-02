package com.yearis.e_commerce.payload.order;

import com.yearis.e_commerce.entity.Address;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BuyNowRequest {

    @NotNull(message = "SKU ID is required")
    private Long skuId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity = 1;

    private String recipientName;

    private String phoneNumber;

    @Valid
    private Address shippingAddress;
}
