package com.ecommerce.cart.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateQuantityRequest(@Min(1) @Max(100) int quantity) {}
