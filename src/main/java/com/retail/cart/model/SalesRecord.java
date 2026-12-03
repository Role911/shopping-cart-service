package com.retail.cart.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "sales_records")
@CompoundIndex(name = "offer_action_date_idx", def = "{'offerId': 1, 'action': 1, 'timestamp': 1}")
public class SalesRecord {
    @Id
    private String id;
    private String cartId;
    private String customerId;
    private String offerId;
    private ItemAction action;
    private Instant timestamp;
}
