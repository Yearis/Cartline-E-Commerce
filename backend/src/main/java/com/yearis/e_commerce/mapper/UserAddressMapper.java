package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.entity.UserAddress;
import com.yearis.e_commerce.payload.user.UserAddressRequest;
import com.yearis.e_commerce.payload.user.UserAddressResponse;
import com.yearis.e_commerce.payload.user.UserAddressUpdateRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface UserAddressMapper {

    UserAddressResponse toResponse(UserAddress userAddress);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "default", source = "isDefault", defaultValue = "false")
    UserAddress toEntity(UserAddressRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "default", ignore = true)
    void updateEntityFromRequest(UserAddressUpdateRequest request, @MappingTarget UserAddress userAddress);
}
