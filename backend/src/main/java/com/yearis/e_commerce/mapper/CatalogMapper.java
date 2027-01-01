package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.document.Catalog;
import com.yearis.e_commerce.document.CatalogVariant;
import com.yearis.e_commerce.payload.catalog.CatalogRequest;
import com.yearis.e_commerce.payload.catalog.CatalogResponse;
import com.yearis.e_commerce.payload.catalog.CatalogUpdateRequest;
import com.yearis.e_commerce.payload.catalog.CatalogVariantRequest;
import com.yearis.e_commerce.payload.catalog.CatalogVariantResponse;
import com.yearis.e_commerce.payload.catalog.CatalogVariantUpdateRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface CatalogMapper {

    CatalogResponse toResponse(Catalog catalog);

    CatalogVariantResponse toVariantResponse(CatalogVariant variant);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "averageRating", ignore = true)
    @Mapping(target = "reviewCount", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Catalog toEntity(CatalogRequest request);

    @Mapping(target = "variantId", ignore = true)
    CatalogVariant toVariantEntity(CatalogVariantRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "variants", ignore = true)
    @Mapping(target = "averageRating", ignore = true)
    @Mapping(target = "reviewCount", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(CatalogUpdateRequest request, @MappingTarget Catalog catalog);

    @Mapping(target = "variantId", ignore = true)
    void updateVariantFromRequest(CatalogVariantUpdateRequest request, @MappingTarget CatalogVariant variant);
}
