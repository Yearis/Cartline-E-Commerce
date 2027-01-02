package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.entity.Order;
import com.yearis.e_commerce.entity.OrderItem;
import com.yearis.e_commerce.payload.order.OrderResponse;
import com.yearis.e_commerce.payload.orderitem.OrderItemResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    OrderResponse toResponse(Order order);

    @Mapping(target = "skuId", source = "sku.id")
    OrderItemResponse toItemResponse(OrderItem item);
}
