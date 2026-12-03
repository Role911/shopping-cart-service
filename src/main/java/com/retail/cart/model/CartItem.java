package com.retail.cart.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {
    private String itemId;
    private String offerId;
    private ItemAction action;
    private List<Price> prices;
}
