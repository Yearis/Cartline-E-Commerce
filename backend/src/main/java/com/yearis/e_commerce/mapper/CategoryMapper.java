package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.entity.Category;
import com.yearis.e_commerce.payload.category.CategoryRequest;
import com.yearis.e_commerce.payload.category.CategoryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponse toResponse(Category category);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "products", ignore = true)
    Category toEntity(CategoryRequest request);
}
