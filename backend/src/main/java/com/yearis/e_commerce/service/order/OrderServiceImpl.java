package com.yearis.e_commerce.service.order;

import com.yearis.e_commerce.document.Catalog;
import com.yearis.e_commerce.document.CatalogVariant;
import com.yearis.e_commerce.entity.*;
import com.yearis.e_commerce.enums.OrderStatus;
import com.yearis.e_commerce.enums.ProductStatus;
import com.yearis.e_commerce.exception.*;
import com.yearis.e_commerce.mapper.OrderMapper;
import com.yearis.e_commerce.mapper.ProductSkuMapper;
import com.yearis.e_commerce.payload.order.BuyNowRequest;
import com.yearis.e_commerce.payload.order.OrderRequest;
import com.yearis.e_commerce.payload.order.OrderResponse;
import com.yearis.e_commerce.repository.catalog.CatalogRepository;
import com.yearis.e_commerce.repository.order.OrderRepository;
import com.yearis.e_commerce.repository.product.ProductSkuRepository;
import com.yearis.e_commerce.security.Utils;
import com.yearis.e_commerce.service.cart.CartService;
import com.yearis.e_commerce.service.product.ProductSkuService;
import com.yearis.e_commerce.service.user.UserAddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    private final ProductSkuRepository productSkuRepository;
    private final CartService cartService;
    private final OrderRepository orderRepository;
    private final CatalogRepository catalogRepository;
    private final UserAddressService userAddressService;
    private final OrderMapper orderMapper;
    private final ProductSkuMapper productSkuMapper;
    private final Utils utils;

    @Override
    @Transactional
    public OrderResponse checkout(OrderRequest orderRequest) {

        User currentUser = utils.currentUser();
        Cart cart = currentUser.getCart();

        if (cart.getCartItems().isEmpty()) {
            throw new ActionNotAllowedException("Cannot place an order with an empty cart.");
        }

        List<String> unavailableItems = cart.getCartItems().stream()
                .filter(cartItem -> cartItem.getSku().getStatus() != ProductStatus.ACTIVE)
                .map(cartItem -> cartItem.getSku().getSkuCode())
                .toList();

        if (!unavailableItems.isEmpty()) {
            throw new ActionNotAllowedException(
                    "The following items in your cart are no longer available: " + String.join(", ", unavailableItems));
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

        Address resolvedAddress = userAddressService.resolveShippingAddressForOrder(
                orderRequest.getShippingAddress(),
                orderRequest.getRecipientName(),
                orderRequest.getPhoneNumber()
        );

        Order order = new Order();
        order.setUser(currentUser);
        order.setOrderDateAndTime(LocalDateTime.now());
        order.setTotalAmount(cart.getTotalAmount());
        order.setShippingAddress(resolvedAddress);
        order.setOrderStatus(OrderStatus.PROCESSING);

        order.setOrderItems(cart.getCartItems().stream()
                .map(cartItem -> {
                    ProductSku sku = cartItem.getSku();
                    Catalog catalog = catalogMap.get(sku.getCatalogId());
                    return buildOrderItem(order, sku, catalog, cartItem.getQuantity(), cartItem.getUnitPrice());
                }).collect(Collectors.toSet())
        );

        cart.getCartItems().forEach(cartItem ->
                productSkuService.reduceStock(cartItem.getSku().getId(), cartItem.getQuantity()));

        Order savedOrder = orderRepository.save(order);

        cartService.clearCart();

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Transactional
    public OrderResponse buyNow(BuyNowRequest buyNowRequest) {
        User currentUser = utils.currentUser();

        ProductSku sku = productSkuRepository.findById(buyNowRequest.getSkuId())
                .orElseThrow(() -> new ProductNotFoundException("SKU not found with id: " + buyNowRequest.getSkuId()));

        if (sku.getStatus() != ProductStatus.ACTIVE) {
            throw new ActionNotAllowedException("This SKU is not available for purchase.");
        }

        if (sku.getInventory() < buyNowRequest.getQuantity()) {
            throw new InventoryException(String.format(
                    "Insufficient inventory for %s (Requested: %d, Available: %d)",
                    sku.getSkuCode(), buyNowRequest.getQuantity(), sku.getInventory()));
        }

        Catalog catalog = catalogRepository.findById(sku.getCatalogId()).orElse(null);

        Address resolvedAddress = userAddressService.resolveShippingAddressForOrder(
                buyNowRequest.getShippingAddress(),
                buyNowRequest.getRecipientName(),
                buyNowRequest.getPhoneNumber()
        );

        BigDecimal unitPrice = productSkuMapper.calculateDiscountedPrice(sku);

        Order order = new Order();
        order.setUser(currentUser);
        order.setOrderDateAndTime(LocalDateTime.now());
        order.setShippingAddress(resolvedAddress);
        order.setOrderStatus(OrderStatus.PROCESSING);

        OrderItem orderItem = buildOrderItem(order, sku, catalog, buyNowRequest.getQuantity(), unitPrice);
        order.setOrderItems(Set.of(orderItem));
        order.setTotalAmount(orderItem.getTotalPrice());

        productSkuService.reduceStock(sku.getId(), buyNowRequest.getQuantity());

        Order savedOrder = orderRepository.save(order);
        
        return orderMapper.toResponse(savedOrder);
    }

    private OrderItem buildOrderItem(Order order, ProductSku sku, Catalog catalog, int quantity, BigDecimal unitPrice) {
        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(order);
        orderItem.setSku(sku);
        orderItem.setSellerId(sku.getSeller().getId());
        orderItem.setSkuCode(sku.getSkuCode());
        orderItem.setDiscount(sku.getDiscount());
        orderItem.setProductName(catalog != null ? catalog.getName() : sku.getSkuCode());
        orderItem.setBrand(catalog != null ? catalog.getBrand() : "Unknown");
        orderItem.setThumbnailUrl(resolveThumbnail(catalog, sku.getVariantId()));
        orderItem.setQuantity(quantity);
        orderItem.setUnitPrice(unitPrice);
        orderItem.setTotalPrice();
        orderItem.setItemStatus(OrderStatus.PROCESSING);
        return orderItem;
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
