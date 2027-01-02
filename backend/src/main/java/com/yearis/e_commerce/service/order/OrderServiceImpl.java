package com.yearis.e_commerce.service.order;

import com.yearis.e_commerce.document.Catalog;
import com.yearis.e_commerce.document.CatalogVariant;
import com.yearis.e_commerce.entity.*;
import com.yearis.e_commerce.enums.OrderStatus;
import com.yearis.e_commerce.exception.*;
import com.yearis.e_commerce.mapper.OrderMapper;
import com.yearis.e_commerce.payload.order.OrderRequest;
import com.yearis.e_commerce.payload.order.OrderResponse;
import com.yearis.e_commerce.repository.catalog.CatalogRepository;
import com.yearis.e_commerce.repository.order.OrderRepository;
import com.yearis.e_commerce.security.Utils;
import com.yearis.e_commerce.service.cart.CartService;
import com.yearis.e_commerce.service.product.ProductSkuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final ProductSkuService productSkuService;
    private final CartService cartService;
    private final OrderRepository orderRepository;
    private final CatalogRepository catalogRepository;
    private final OrderMapper orderMapper;
    private final Utils utils;

    @Override
    @Transactional
    public OrderResponse placeOrder(OrderRequest orderRequest) {

        User currentUser = utils.currentUser();
        Cart cart = currentUser.getCart();

        if (cart.getCartItems().isEmpty()) {
            throw new ActionNotAllowedException("Cannot place an order with an empty cart.");
        }

        List<String> outOfStockItemsList = cart.getCartItems().stream()
                .filter(cartItem -> cartItem.getSku().getInventory() < cartItem.getQuantity())
                .map(cartItem -> String.format("%s (Requested: %d, Available: %d)",
                        cartItem.getSku().getSkuCode(),
                        cartItem.getQuantity(),
                        cartItem.getSku().getInventory()))
                .toList();

        if (!outOfStockItemsList.isEmpty()) {
            String message = "We are unable to fulfill your order due to insufficient inventory for the following items: "
                    + String.join(", ", outOfStockItemsList)
                    + ". Please adjust your cart quantities.";
            throw new InventoryException(message);
        }

        Set<String> catalogIds = cart.getCartItems().stream()
                .map(item -> item.getSku().getCatalogId())
                .collect(Collectors.toSet());

        Map<String, Catalog> catalogMap = catalogRepository.findAllById(catalogIds).stream()
                .collect(Collectors.toMap(Catalog::getId, Function.identity()));

        Order order = new Order();
        order.setUser(currentUser);
        order.setOrderDateAndTime(LocalDateTime.now());
        order.setTotalAmount(cart.getTotalAmount());
        order.setShippingAddress(orderRequest.getShippingAddress());
        order.setOrderStatus(OrderStatus.PROCESSING);

        order.setOrderItems(cart.getCartItems().stream()
                .map(cartItem -> {
                    ProductSku sku = cartItem.getSku();
                    Catalog catalog = catalogMap.get(sku.getCatalogId());

                    OrderItem orderItem = new OrderItem();
                    orderItem.setOrder(order);
                    orderItem.setSku(sku);
                    orderItem.setSellerId(sku.getSeller().getId());
                    orderItem.setSkuCode(sku.getSkuCode());
                    orderItem.setDiscount(sku.getDiscount());
                    orderItem.setProductName(catalog != null ? catalog.getName() : sku.getSkuCode());
                    orderItem.setBrand(catalog != null ? catalog.getBrand() : "Unknown");
                    orderItem.setThumbnailUrl(resolveThumbnail(catalog, sku.getVariantId()));
                    orderItem.setQuantity(cartItem.getQuantity());
                    orderItem.setUnitPrice(cartItem.getUnitPrice());
                    orderItem.setTotalPrice();
                    orderItem.setItemStatus(OrderStatus.PROCESSING);
                    return orderItem;
                }).collect(Collectors.toSet())
        );

        cart.getCartItems().forEach(cartItem ->
                productSkuService.reduceStock(cartItem.getSku().getId(), cartItem.getQuantity()));

        Order savedOrder = orderRepository.save(order);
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

        if (!Set.of(OrderStatus.PENDING, OrderStatus.PROCESSING).contains(order.getOrderStatus())) {
            throw new ActionNotAllowedException("Order cannot be cancelled because it is already " + order.getOrderStatus());
        }

        order.getOrderItems().forEach(orderItem -> {
            if (orderItem.getSku() != null) {
                productSkuService.increaseStock(orderItem.getSku().getId(), orderItem.getQuantity());
            }
            orderItem.setItemStatus(OrderStatus.CANCELLED);
        });

        order.setOrderStatus(OrderStatus.CANCELLED);

        Order savedOrder = orderRepository.save(order);
        return orderMapper.toResponse(savedOrder);
    }

    private String resolveThumbnail(Catalog catalog, String variantId) {
        if (catalog == null) {
            return null;
        }
        CatalogVariant variant = catalog.getVariants().stream()
                .filter(v -> v.getVariantId().equals(variantId))
                .findFirst()
                .orElse(null);

        if (variant != null && variant.getImageUrls() != null && !variant.getImageUrls().isEmpty()) {
            return variant.getImageUrls().get(0);
        }
        if (catalog.getImageUrls() != null && !catalog.getImageUrls().isEmpty()) {
            return catalog.getImageUrls().get(0);
        }
        return null;
    }
}
