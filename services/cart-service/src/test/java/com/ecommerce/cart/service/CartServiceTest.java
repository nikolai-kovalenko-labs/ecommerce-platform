package com.ecommerce.cart.service;

import com.ecommerce.cart.client.ProductClient;
import com.ecommerce.cart.client.ProductView;
import com.ecommerce.cart.domain.CartItem;
import com.ecommerce.cart.repository.CartRepository;
import com.ecommerce.common.web.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock CartRepository carts;
    @Mock ProductClient products;

    CartService service;
    final UUID userId = UUID.randomUUID();
    final UUID productId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new CartService(carts, products);
    }

    @Test
    void addingExistingProductIncreasesQuantity() {
        when(products.getProduct(productId)).thenReturn(new ProductView(productId, "Mat", new BigDecimal("10.00"), true));
        when(carts.find(userId, productId)).thenReturn(Optional.of(new CartItem(productId, "Mat", new BigDecimal("10.00"), 2)));
        when(carts.findAll(userId)).thenReturn(List.of());

        service.addItem(userId, productId, 3);

        ArgumentCaptor<CartItem> saved = ArgumentCaptor.forClass(CartItem.class);
        verify(carts).save(any(), saved.capture());
        assertEquals(5, saved.getValue().quantity());
    }

    @Test
    void inactiveProductCannotBeAdded() {
        when(products.getProduct(productId)).thenReturn(new ProductView(productId, "Mat", new BigDecimal("10.00"), false));

        assertThrows(ApiException.class, () -> service.addItem(userId, productId, 1));
        verify(carts, never()).save(any(), any());
    }

    @Test
    void quantityAboveLimitIsRejected() {
        when(products.getProduct(productId)).thenReturn(new ProductView(productId, "Mat", new BigDecimal("10.00"), true));
        when(carts.find(userId, productId)).thenReturn(Optional.of(new CartItem(productId, "Mat", new BigDecimal("10.00"), 99)));

        assertThrows(ApiException.class, () -> service.addItem(userId, productId, 5));
    }
}
