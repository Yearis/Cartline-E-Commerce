package com.yearis.e_commerce.service.user;

import com.yearis.e_commerce.entity.Address;
import com.yearis.e_commerce.payload.user.UserAddressRequest;
import com.yearis.e_commerce.payload.user.UserAddressResponse;
import com.yearis.e_commerce.payload.user.UserAddressUpdateRequest;

import java.util.List;

public interface UserAddressService {

    UserAddressResponse addAddress(UserAddressRequest request);

    List<UserAddressResponse> getMyAddresses();

    UserAddressResponse getAddressById(Long addressId);

    UserAddressResponse updateAddress(Long addressId, UserAddressUpdateRequest request);

    UserAddressResponse setDefaultAddress(Long addressId);

    void deleteAddress(Long addressId);

    Address resolveShippingAddressForOrder(Address shippingAddress, String recipientName, String phoneNumber);
}
