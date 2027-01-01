package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.entity.Seller;
import com.yearis.e_commerce.payload.seller.SellerInfo;
import com.yearis.e_commerce.payload.seller.SellerRequest;
import com.yearis.e_commerce.payload.seller.SellerResponse;
import com.yearis.e_commerce.payload.seller.SellerUpdateRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface SellerMapper {

    SellerInfo toInfo(Seller seller);

    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "businessAddress", source = "address")
    @Mapping(target = "rating", source = "averageRating")
    SellerResponse toResponse(Seller seller);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "address", source = "businessAddress")
    @Mapping(target = "sellerStatus", ignore = true)
    @Mapping(target = "averageRating", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "reviews", ignore = true)
    Seller toEntity(SellerRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "address", source = "businessAddress")
    @Mapping(target = "sellerStatus", ignore = true)
    @Mapping(target = "averageRating", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "reviews", ignore = true)
    void updateEntityFromRequest(SellerUpdateRequest request, @MappingTarget Seller seller);
}
