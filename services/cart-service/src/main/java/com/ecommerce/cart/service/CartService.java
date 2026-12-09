package com.ecommerce.cart.service;

import com.ecommerce.cart.client.ProductClient;
import com.ecommerce.cart.client.ProductView;
import com.ecommerce.cart.domain.CartItem;
import com.ecommerce.cart.repository.CartRepository;
import com.ecommerce.cart.web.CartResponse;
import com.ecommerce.common.web.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CartService {

    static final int MAX_QUANTITY_PER_ITEM = 100;

    private final CartRepository carts;
    private final ProductClient products;

    public CartResponse get(UUID userId) {
        List<CartItem> items = carts.findAll(userId).stream()
                .sorted(Comparator.comparing(CartItem::name))
                .toList();
        return CartResponse.of(items);
    }

    public CartResponse addItem(UUID userId, UUID productId, int quantity) {
        ProductView product = products.getProduct(productId);
        if (!product.active()) {
            throw ApiException.badRequest("Product is not available: " + product.name());
        }
        int newQuantity = carts.find(userId, productId).map(CartItem::quantity).orElse(0) + quantity;
        requireValidQuantity(newQuantity);
        // Refresh the price snapshot every time the item is touched
        carts.save(userId, new CartItem(product.id(), product.name(), product.price(), newQuantity));
        return get(userId);
    }

    public CartResponse updateQuantity(UUID userId, UUID productId, int quantity) {
        requireValidQuantity(quantity);
        CartItem existing = carts.find(userId, productId)
                .orElseThrow(() -> ApiException.notFound("Item not in cart: " + productId));
        carts.save(userId, existing.withQuantity(quantity));
        return get(userId);
    }

    public CartResponse removeItem(UUID userId, UUID productId) {
        carts.remove(userId, productId);
        return get(userId);
    }

    public void clear(UUID userId) {
        carts.clear(userId);
    }

    private static void requireValidQuantity(int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY_PER_ITEM) {
            throw ApiException.badRequest("Quantity must be between 1 and " + MAX_QUANTITY_PER_ITEM);
        }
    }
}
