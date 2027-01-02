package com.yearis.e_commerce.payload.orderitem;

import com.yearis.e_commerce.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItemResponse {

    private Long id;

    private Long skuId;

    private Long sellerId;

    private String productName;

    private String brand;

    private String skuCode;

    private BigDecimal discount;

    private String thumbnailUrl;

    private int quantity;

    private BigDecimal unitPrice;

    private BigDecimal totalPrice;

    private OrderStatus itemStatus;

    private String trackingNumber;

    private String carrier;
}
