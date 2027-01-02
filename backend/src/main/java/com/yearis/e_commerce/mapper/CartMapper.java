package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.entity.Cart;
import com.yearis.e_commerce.entity.CartItem;
import com.yearis.e_commerce.payload.cart.CartResponse;
import com.yearis.e_commerce.payload.cartitem.CartItemResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = { ProductSkuMapper.class })
public interface CartMapper {

    @Mapping(target = "items", source = "cartItems")
    CartResponse toResponse(Cart cart);

    CartItemResponse toItemResponse(CartItem item);
}
