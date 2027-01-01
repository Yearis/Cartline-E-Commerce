package com.yearis.e_commerce.mapper;

import com.yearis.e_commerce.entity.Order;
import com.yearis.e_commerce.entity.OrderItem;
import com.yearis.e_commerce.payload.order.OrderResponse;
import com.yearis.e_commerce.payload.orderitem.OrderItemResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = { ProductMapper.class })
public interface OrderMapper {

    OrderResponse toResponse(Order order);

    OrderItemResponse toItemResponse(OrderItem item);
}
