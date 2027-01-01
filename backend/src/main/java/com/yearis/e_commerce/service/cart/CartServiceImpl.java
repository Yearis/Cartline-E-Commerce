package com.yearis.e_commerce.service.cart;

import com.yearis.e_commerce.entity.Cart;
import com.yearis.e_commerce.entity.CartItem;
import com.yearis.e_commerce.entity.Product;
import com.yearis.e_commerce.entity.User;
import com.yearis.e_commerce.exception.CartItemNotFoundException;
import com.yearis.e_commerce.exception.InventoryException;
import com.yearis.e_commerce.exception.ProductNotFoundException;
import com.yearis.e_commerce.mapper.CartMapper;
import com.yearis.e_commerce.security.Utils;
import com.yearis.e_commerce.payload.cart.CartResponse;
import com.yearis.e_commerce.payload.cartitem.CartItemRequest;
import com.yearis.e_commerce.repository.cart.CartRepository;
import com.yearis.e_commerce.repository.product.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartServiceImpl implements CartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;
    private final CartMapper cartMapper;
    private final Utils utils;

    private void calculateCartTotal(Cart cart) {
        // no we recalculate the total price of the cart
        BigDecimal totalCartAmount = cart.getCartItems().stream()
                .map(item -> item.getTotalPrice())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        cart.setTotalAmount(totalCartAmount);
    }

    private BigDecimal calculateDiscountedPrice(Product product) {

        // we take the product's discount and calculate the unit price for 1
        if (product.getDiscount() != null && product.getDiscount().compareTo(BigDecimal.ZERO) > 0) {

            BigDecimal discountAmount = product.getPrice()
                    .multiply(product.getDiscount())
                    .divide(new BigDecimal("100"), RoundingMode.HALF_UP);

            return product.getPrice().subtract(discountAmount);
        }
        // or else it's the original price
        return product.getPrice();
    }

    @Override
    @Transactional
    public CartResponse addToCart(CartItemRequest cartItem) {

        // 1st we get our current user
        User currentUser = utils.currentUser();

        // now we can directly get the cart rather than using repository for it
        Cart userCart = currentUser.getCart();

        // we need to check if the product to be added exists or not
        Product product = productRepository.findById(cartItem.getProductId())
                .orElseThrow(() -> new ProductNotFoundException("Product with ID " + cartItem.getProductId() + " not found"));

        // now we check if the product's inventory has sufficient stock or not
        if (product.getInventory() < cartItem.getQuantity()) {

            throw new InventoryException("Not enough inventory!!\nAvailable Stock: " + product.getInventory());
        }

        // now we check if the product is already in the cart or not
        // if it is we just increase the quantity in cart
        // we use optional as we don't know if it exists or not
        Optional<CartItem> existingItem = userCart.getCartItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findAny();

        // now if existing item is there we simply update its quantity else we add it
        if (existingItem.isPresent()) {

            // we add the current quantity to new quantity
            int newQuantity = existingItem.get().getQuantity() + cartItem.getQuantity();

            // now we check if it doesn't exceed inventory
            if (newQuantity > product.getInventory()) {

                throw new InventoryException("Cant add more!!\nAvailable Stock: " + product.getInventory());
            }

            existingItem.get().setQuantity(newQuantity);
            existingItem.get().setTotalPrice();
        } else {
            // if it's not present we add it to cart
            CartItem newItem = new CartItem();
            newItem.setProduct(product);
            newItem.setCart(userCart);
            newItem.setQuantity(cartItem.getQuantity());
            newItem.setUnitPrice(calculateDiscountedPrice(product));
            newItem.setTotalPrice();

            userCart.getCartItems().add(newItem);
        }

        // now we update the cart total
        calculateCartTotal(userCart);

        // now we save
        Cart savedCart = cartRepository.save(userCart);

        return cartMapper.toResponse(savedCart);
    }

    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart() {

        // get the current user
        User currentUser = utils.currentUser();

        // we can now directly get the cart
        Cart cart = currentUser.getCart();

        return cartMapper.toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse decreaseItemQuantity(Long cartItemId) {

        // get the current user
        User currentUser = utils.currentUser();

        // 1st we check if cart exists or not
        Cart cart = currentUser.getCart();

        // then we check if the item we want to remove is present in the cart or not
        CartItem existingItem = cart.getCartItems().stream()
                .filter(items -> items.getId().equals(cartItemId))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException("Item with ID " + cartItemId + " not found in cart"));

        if (existingItem.getQuantity() <= 1) {

            return removeItemFromCart(cartItemId);
        }

        int newQuantity = existingItem.getQuantity() - 1;
        existingItem.setQuantity(newQuantity);

        // now we calculate new total of item
        existingItem.setTotalPrice();

        // now we set new cart total
        calculateCartTotal(cart);

        Cart savedCart = cartRepository.save(cart);

        return cartMapper.toResponse(savedCart);
    }

    @Override
    @Transactional
    public CartResponse removeItemFromCart(Long cartItemId) {

        // get the current user
        User currentUser = utils.currentUser();

        // 1st we check if cart exists or not
        Cart cart = currentUser.getCart();

        // then we check if the item we want to remove is present in the cart or not
        CartItem existingItem = cart.getCartItems().stream()
                .filter(items -> items.getId().equals(cartItemId))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException("Item with ID " + cartItemId + " not found in cart"));

        // we removed it
        cart.getCartItems().remove(existingItem);

        // now we fix
        calculateCartTotal(cart);

        Cart savedCart = cartRepository.save(cart);

        return cartMapper.toResponse(savedCart);
    }

    @Override
    @Transactional
    public CartResponse clearCart() {

        // get the current user
        User currentUser = utils.currentUser();

        // 1st we check if cart exists or not
        Cart cart = currentUser.getCart();

        // we remove everything from list
        cart.getCartItems().clear();

        // we set the totalAmount to 0
        cart.setTotalAmount(BigDecimal.ZERO);

        Cart savedCart = cartRepository.save(cart);

        return cartMapper.toResponse(savedCart);
    }
}
