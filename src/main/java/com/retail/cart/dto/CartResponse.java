package com.retail.cart.dto;

import com.retail.cart.model.CartItem;
import com.retail.cart.model.ShoppingCart;

import java.time.Instant;
import java.util.List;

public record CartResponse(
        String id,
        String customerId,
        List<CartItem> items,
        Instant updatedAt
) {
    public static CartResponse from(ShoppingCart cart) {
        return new CartResponse(
                cart.getId(),
                cart.getCustomerId(),
                cart.getItems(),
                cart.getUpdatedAt()
        );
    }
}
