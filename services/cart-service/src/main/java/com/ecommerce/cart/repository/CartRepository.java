package com.ecommerce.cart.repository;

import com.ecommerce.cart.domain.CartItem;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cart persistence: one Redis hash per user (key "cart:{userId}", field = productId, value = item JSON).
 * Item-level hash operations avoid read-modify-write of a whole cart blob, and the TTL expires abandoned carts.
 */
@Repository
public class CartRepository {

    private static final Duration TTL = Duration.ofDays(7);
    private final RedisTemplate<String, CartItem> template;

    public CartRepository(RedisTemplate<String, CartItem> cartRedisTemplate) {
        this.template = cartRedisTemplate;
    }

    public List<CartItem> findAll(UUID userId) {
        return hash().values(key(userId));
    }

    public Optional<CartItem> find(UUID userId, UUID productId) {
        return Optional.ofNullable(hash().get(key(userId), productId.toString()));
    }

    public void save(UUID userId, CartItem item) {
        hash().put(key(userId), item.productId().toString(), item);
        template.expire(key(userId), TTL);
    }

    public void remove(UUID userId, UUID productId) {
        hash().delete(key(userId), productId.toString());
    }

    public void clear(UUID userId) {
        template.delete(key(userId));
    }

    private HashOperations<String, String, CartItem> hash() {
        return template.opsForHash();
    }

    private static String key(UUID userId) {
        return "cart:" + userId;
    }
}
