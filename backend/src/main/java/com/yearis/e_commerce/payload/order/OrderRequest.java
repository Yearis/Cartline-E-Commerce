package com.yearis.e_commerce.payload.order;

import com.yearis.e_commerce.entity.Address;
import jakarta.validation.Valid;
import lombok.Data;

@Data
public class OrderRequest {

    private String recipientName;

    private String phoneNumber;

    @Valid
    private Address shippingAddress;
}
