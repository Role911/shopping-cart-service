package com.retail.cart.service;

import com.retail.cart.dto.AddItemRequest;
import com.retail.cart.exception.CartNotFoundException;
import com.retail.cart.model.CartItem;
import com.retail.cart.model.ItemAction;
import com.retail.cart.model.SalesRecord;
import com.retail.cart.model.ShoppingCart;
import com.retail.cart.repository.SalesRecordRepository;
import com.retail.cart.repository.ShoppingCartRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShoppingCartService {

    private final ShoppingCartRepository cartRepository;
    private final SalesRecordRepository salesRepository;

    @Transactional(readOnly = true)
    public ShoppingCart getCart(String customerId) {
        return cartRepository.findByCustomerId(customerId)
                .orElseGet(() -> {
                    ShoppingCart emptyCart = new ShoppingCart();
                    emptyCart.setCustomerId(customerId);
                    return emptyCart;
                });
    }

    @Transactional(rollbackFor = Exception.class)
    public ShoppingCart addItems(String customerId, List<AddItemRequest> requests) {
        ShoppingCart cart = cartRepository.findByCustomerId(customerId)
                .orElseGet(() -> {
                    ShoppingCart newCart = new ShoppingCart();
                    newCart.setCustomerId(customerId);
                    return newCart;
                });

        List<CartItem> addedItems = new ArrayList<>();
        for (AddItemRequest request : requests) {
            CartItem item = new CartItem(
                    UUID.randomUUID().toString(),
                    request.getOfferId(),
                    request.getAction(),
                    request.getPrices()
            );
            cart.getItems().add(item);
            addedItems.add(item);
        }

        cart.setUpdatedAt(Instant.now());
        ShoppingCart savedCart = cartRepository.save(cart);

        Instant now = Instant.now();
        List<SalesRecord> salesRecords = addedItems.stream()
                .map(item -> new SalesRecord(
                        null,
                        savedCart.getId(),
                        customerId,
                        item.getOfferId(),
                        item.getAction(),
                        now
                ))
                .toList();

        salesRepository.saveAll(salesRecords);

        log.info("Added {} item(s) to cart {} for customer {}", addedItems.size(), savedCart.getId(), customerId);
        return savedCart;
    }

    @Transactional(rollbackFor = Exception.class)
    public ShoppingCart removeItem(String customerId, String itemId) {
        ShoppingCart cart = cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new CartNotFoundException("Cart not found for customer: " + customerId));

        boolean removed = cart.getItems().removeIf(item -> item.getItemId().equals(itemId));
        if (!removed) {
            throw new IllegalArgumentException("Item " + itemId + " does not exist in cart.");
        }

        cart.setUpdatedAt(Instant.now());
        return cartRepository.save(cart);
    }

    @Transactional(rollbackFor = Exception.class)
    public void evictCart(String customerId) {
        if (!cartRepository.existsByCustomerId(customerId)) {
            throw new CartNotFoundException("Cart not found for customer: " + customerId);
        }
        cartRepository.deleteByCustomerId(customerId);
        log.info("Evicted cart for customer {}", customerId);
    }

    @Transactional(readOnly = true)
    public long getOfferStatistics(String offerId, ItemAction action, Instant start, Instant end) {
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start date must be before end date.");
        }
        return salesRepository.countByOfferIdAndActionAndTimestampBetween(offerId, action, start, end);
    }
}
