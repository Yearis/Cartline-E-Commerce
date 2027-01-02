package com.yearis.e_commerce.payload.user;

import com.yearis.e_commerce.entity.Address;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UserAddressRequest {

    @NotBlank(message = "Address label is required (e.g., Home, Work)")
    private String label;

    @NotBlank(message = "Recipient name is required")
    private String recipientName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\d{10,12}$", message = "Phone number must be between 10 and 12 digits")
    private String phoneNumber;

    @NotNull(message = "Address details are required")
    @Valid
    private Address address;

    private Boolean isDefault = false;
}
