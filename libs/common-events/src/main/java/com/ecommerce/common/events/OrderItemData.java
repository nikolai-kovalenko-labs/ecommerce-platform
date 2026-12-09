package com.ecommerce.common.events;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemData(UUID productId, String productName, int quantity, BigDecimal unitPrice) {}
