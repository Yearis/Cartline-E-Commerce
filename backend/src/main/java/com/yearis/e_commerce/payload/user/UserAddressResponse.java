package com.yearis.e_commerce.payload.user;

import com.yearis.e_commerce.entity.Address;
import lombok.Data;

@Data
public class UserAddressResponse {

    private Long id;

    private String label;

    private String recipientName;

    private String phoneNumber;

    private Address address;

    private boolean isDefault;
}
