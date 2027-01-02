package com.yearis.e_commerce.controller.user;

import com.yearis.e_commerce.payload.user.UserAddressRequest;
import com.yearis.e_commerce.payload.user.UserAddressResponse;
import com.yearis.e_commerce.payload.user.UserAddressUpdateRequest;
import com.yearis.e_commerce.service.user.UserAddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "User Address REST API", description = "Saved shipping address book for users")
@RestController
@RequestMapping("/api/user/addresses")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class UserAddressController {

    private final UserAddressService userAddressService;

    @Operation(summary = "Add Address", description = "Save a new shipping address (first address becomes default)")
    @PostMapping
    public ResponseEntity<UserAddressResponse> addAddress(@Valid @RequestBody UserAddressRequest request) {
        return new ResponseEntity<>(userAddressService.addAddress(request), HttpStatus.CREATED);
    }

    @Operation(summary = "Get My Addresses", description = "List all saved addresses for the current user")
    @GetMapping
    public ResponseEntity<List<UserAddressResponse>> getMyAddresses() {
        return ResponseEntity.ok(userAddressService.getMyAddresses());
    }

    @Operation(summary = "Get Address by ID")
    @GetMapping("/{addressId}")
    public ResponseEntity<UserAddressResponse> getAddressById(@PathVariable Long addressId) {
        return ResponseEntity.ok(userAddressService.getAddressById(addressId));
    }

    @Operation(summary = "Update Address")
    @PutMapping("/{addressId}")
    public ResponseEntity<UserAddressResponse> updateAddress(
            @PathVariable Long addressId,
            @Valid @RequestBody UserAddressUpdateRequest request) {
        return ResponseEntity.ok(userAddressService.updateAddress(addressId, request));
    }

    @Operation(summary = "Set Default Address")
    @PatchMapping("/{addressId}/default")
    public ResponseEntity<UserAddressResponse> setDefaultAddress(@PathVariable Long addressId) {
        return ResponseEntity.ok(userAddressService.setDefaultAddress(addressId));
    }

    @Operation(summary = "Delete Address")
    @DeleteMapping("/{addressId}")
    public ResponseEntity<String> deleteAddress(@PathVariable Long addressId) {
        userAddressService.deleteAddress(addressId);
        return ResponseEntity.ok("Address deleted successfully.");
    }
}
