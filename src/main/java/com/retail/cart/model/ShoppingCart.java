package com.retail.cart.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "shopping_carts")
public class ShoppingCart {

    @Id
    private String id;

    @Indexed(unique = true)
    private String customerId;

    @Version
    private Long version;

    private List<CartItem> items = new ArrayList<>();
    private Instant updatedAt = Instant.now();
}
