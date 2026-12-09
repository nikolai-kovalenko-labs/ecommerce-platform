package com.ecommerce.user.web;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, UserResponse user) {}
