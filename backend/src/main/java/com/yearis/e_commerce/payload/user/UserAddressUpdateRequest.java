package com.yearis.e_commerce.payload.user;

import com.yearis.e_commerce.entity.Address;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UserAddressUpdateRequest {

    private String label;

    private String recipientName;

    @Pattern(regexp = "^\\d{10,12}$", message = "Phone number must be between 10 and 12 digits")
    private String phoneNumber;

    @Valid
    private Address address;

    private Boolean isDefault;
}
