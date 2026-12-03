package com.retail.cart.dto;

import com.retail.cart.model.ItemAction;

import java.time.Instant;

public record SalesStatResponse(
        String offerId,
        ItemAction action,
        Instant start,
        Instant end,
        long count
) {}
