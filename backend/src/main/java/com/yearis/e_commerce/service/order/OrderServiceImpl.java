package com.yearis.e_commerce.service.order;

import com.yearis.e_commerce.entity.*;
import com.yearis.e_commerce.enums.OrderStatus;
import com.yearis.e_commerce.exception.*;
import com.yearis.e_commerce.mapper.OrderMapper;
import com.yearis.e_commerce.security.Utils;
import com.yearis.e_commerce.payload.order.OrderRequest;
import com.yearis.e_commerce.payload.order.OrderResponse;

import com.yearis.e_commerce.repository.order.OrderRepository;
import com.yearis.e_commerce.service.cart.CartService;
import com.yearis.e_commerce.service.product.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final ProductService productService;
    private final CartService cartService;
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final Utils utils;

    @Override
    @Transactional
    public OrderResponse placeOrder(OrderRequest orderRequest) {

        // get current user
        User currentUser = utils.currentUser();

        // to add to a cart we 1st get the cart
        Cart cart = currentUser.getCart();

        if (cart.getCartItems().isEmpty()) {
            throw new ActionNotAllowedException("Cannot place an order with an empty cart.");
        }

        // now we check the inventory
        List<String> outOfStockItemsList = cart.getCartItems().stream()
                .filter(cartItem -> cartItem.getProduct().getInventory() < cartItem.getQuantity())
                .map(cartItem -> String.format("%s (Requested: %d, Available: %d)",
                        cartItem.getProduct().getName(),
                        cartItem.getQuantity(),
                        cartItem.getProduct().getInventory()))
                .toList();

        // if the list does contain such elements we will throw an error
        if (!outOfStockItemsList.isEmpty()) {
            String message = "We are unable to fulfill your order due to insufficient inventory for the following items: "
                    + String.join(", ", outOfStockItemsList)
                    + ". Please adjust your cart quantities.";

            throw new InventoryException(message);
        }

        // payment method for future

        // now we make a new order
        Order order = new Order();
        order.setUser(currentUser);
        order.setOrderDateAndTime(LocalDateTime.now());
        order.setTotalAmount(cart.getTotalAmount());
        order.setShippingAddress(orderRequest.getShippingAddress());

        order.setOrderItems(cart.getCartItems().stream()
                .map(cartItem -> {
                    OrderItem orderItem = new OrderItem();
                    // we don't set the id here as its auto-incremented
                    orderItem.setOrder(order);
                    orderItem.setProduct(cartItem.getProduct());
                    orderItem.setQuantity(cartItem.getQuantity());
                    orderItem.setUnitPrice(cartItem.getUnitPrice());
                    orderItem.setTotalPrice();
                    return orderItem;
                }).collect(Collectors.toSet())
        );

        order.setOrderStatus(OrderStatus.PROCESSING);

        // now we decrease the inventory for each item
        cart.getCartItems().forEach(cartItem ->
                productService.reduceStock(cartItem.getProduct().getId(), cartItem.getQuantity()));

        // and now we save the order
        Order savedOrder = orderRepository.save(order);

        // now we clear user's cart
        cartService.clearCart();

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId) {

        User currentUser = utils.currentUser();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order with ID " + orderId + " not found"));

        if (!order.getUser().getId().equals(currentUser.getId())) {

            throw new ResourceAccessDeniedException("You cannot view this order.");
        }

        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrder() {

        User currentUser = utils.currentUser();

        return currentUser.getOrders().stream()
                .map(orderMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long orderId) {

        User currentUser = utils.currentUser();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order with ID " + orderId + " not found"));

        if (!order.getUser().getId().equals(currentUser.getId())) {

            throw new ActionNotAllowedException("You cannot cancel this order.");
        }

        // now we check if order status is beyond processing then it's not possible
        if (!Set.of(
                OrderStatus.PENDING, 
                OrderStatus.PROCESSING
            ).contains(order.getOrderStatus())) {

            throw new ActionNotAllowedException("Order cannot be cancelled because it is already " + order.getOrderStatus());
        }
        
        // Unnecessary work
        /*
            if (Set.of(
                        OrderStatus.IN_TRANSIT,
                        OrderStatus.ARRIVED_AT_HUB,
                        OrderStatus.OUT_FOR_DELIVERY,
                        OrderStatus.DELIVERED,
                        OrderStatus.CANCELLED
                    ).contains(order.getOrderStatus())) {

                throw new ActionNotAllowedException("Order cannot be cancelled because it is already " + order.getOrderStatus());
            }
         */

        // now we restock
        order.getOrderItems().forEach(orderItem ->
            productService.increaseStock(orderItem.getProduct().getId(), orderItem.getQuantity()));

        order.setOrderStatus(OrderStatus.CANCELLED);

        Order savedOrder = orderRepository.save(order);
        return orderMapper.toResponse(savedOrder);
    }
}
