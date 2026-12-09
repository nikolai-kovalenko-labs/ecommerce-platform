package com.ecommerce.cart.config;

import com.ecommerce.cart.domain.CartItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, CartItem> cartRedisTemplate(RedisConnectionFactory factory, ObjectMapper mapper) {
        var template = new RedisTemplate<String, CartItem>();
        template.setConnectionFactory(factory);
        var strings = new StringRedisSerializer();
        template.setKeySerializer(strings);
        template.setHashKeySerializer(strings);
        template.setHashValueSerializer(new Jackson2JsonRedisSerializer<>(mapper, CartItem.class));
        template.afterPropertiesSet();
        return template;
    }
}
