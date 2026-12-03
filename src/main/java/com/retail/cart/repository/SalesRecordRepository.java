package com.retail.cart.repository;

import com.retail.cart.model.ItemAction;
import com.retail.cart.model.SalesRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;

public interface SalesRecordRepository extends MongoRepository<SalesRecord, String> {
    long countByOfferIdAndActionAndTimestampBetween(
            String offerId,
            ItemAction action,
            Instant start,
            Instant end
    );
}
