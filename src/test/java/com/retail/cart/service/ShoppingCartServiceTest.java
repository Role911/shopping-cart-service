package com.retail.cart.service;

import com.retail.cart.dto.AddItemRequest;
import com.retail.cart.exception.CartNotFoundException;
import com.retail.cart.model.*;
import com.retail.cart.repository.SalesRecordRepository;
import com.retail.cart.repository.ShoppingCartRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock
    private ShoppingCartRepository cartRepository;

    @Mock
    private SalesRecordRepository salesRepository;

    @InjectMocks
    private ShoppingCartService cartService;

    private AddItemRequest sampleRequest;

    @BeforeEach
    void setUp() {
        OneTimePrice oneTimePrice = new OneTimePrice();
        oneTimePrice.setValue(new BigDecimal("599.99"));

        RecurringPrice recurringPrice = new RecurringPrice();
        recurringPrice.setValue(new BigDecimal("9.99"));
        recurringPrice.setRecurrenceCount(24);
        recurringPrice.setRecurrenceUnit(RecurrenceUnit.MONTHS);

        sampleRequest = new AddItemRequest();
        sampleRequest.setOfferId("offer-phillips-tv-55");
        sampleRequest.setAction(ItemAction.ADD);
        sampleRequest.setPrices(List.of(oneTimePrice, recurringPrice));
    }

    @Test
    void getCart_WhenCartDoesNotExist_ReturnsEmptyCartForCustomer() {
        when(cartRepository.findByCustomerId("cust-1")).thenReturn(Optional.empty());

        ShoppingCart cart = cartService.getCart("cust-1");

        assertThat(cart.getId()).isNull();
        assertThat(cart.getCustomerId()).isEqualTo("cust-1");
        assertThat(cart.getItems()).isEmpty();
    }

    @Test
    void addItems_SavesCartAndRecordsSalesEvents() {
        when(cartRepository.findByCustomerId("cust-1")).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(inv -> {
            ShoppingCart c = inv.getArgument(0);
            c.setId("cart-generated-id-1");
            return c;
        });

        ShoppingCart result = cartService.addItems("cust-1", List.of(sampleRequest));

        assertThat(result.getId()).isEqualTo("cart-generated-id-1");
        assertThat(result.getCustomerId()).isEqualTo("cust-1");
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getOfferId()).isEqualTo("offer-phillips-tv-55");
        assertThat(result.getItems().get(0).getItemId()).isNotBlank();

        verify(cartRepository, times(1)).save(any(ShoppingCart.class));
        verify(salesRepository, times(1)).saveAll(anyList());
    }

    @Test
    void removeItem_WhenItemExists_RemovesItAndSavesCart() {
        CartItem item = new CartItem("item-123", "offer-tv", ItemAction.ADD, sampleRequest.getPrices());
        ShoppingCart existingCart = new ShoppingCart();
        existingCart.setId("cart-1");
        existingCart.setCustomerId("cust-1");
        existingCart.setItems(new ArrayList<>(List.of(item)));

        when(cartRepository.findByCustomerId("cust-1")).thenReturn(Optional.of(existingCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(inv -> inv.getArgument(0));

        ShoppingCart updated = cartService.removeItem("cust-1", "item-123");

        assertThat(updated.getItems()).isEmpty();
        verify(cartRepository).save(existingCart);
    }

    @Test
    void removeItem_WhenItemDoesNotExist_ThrowsIllegalArgumentException() {
        ShoppingCart existingCart = new ShoppingCart();
        existingCart.setId("cart-1");
        existingCart.setCustomerId("cust-1");
        existingCart.setItems(new ArrayList<>());

        when(cartRepository.findByCustomerId("cust-1")).thenReturn(Optional.of(existingCart));

        assertThatThrownBy(() -> cartService.removeItem("cust-1", "non-existent-item"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not exist");

        verify(cartRepository, never()).save(any());
    }

    @Test
    void evictCart_WhenCartExists_DeletesCart() {
        when(cartRepository.existsByCustomerId("cust-1")).thenReturn(true);

        cartService.evictCart("cust-1");

        verify(cartRepository).deleteByCustomerId("cust-1");
    }

    @Test
    void evictCart_WhenCartMissing_ThrowsCartNotFoundException() {
        when(cartRepository.existsByCustomerId("cust-1")).thenReturn(false);

        assertThatThrownBy(() -> cartService.evictCart("cust-1"))
                .isInstanceOf(CartNotFoundException.class);
    }

    @Test
    void getOfferStatistics_WhenStartAfterEnd_ThrowsIllegalArgumentException() {
        Instant now = Instant.now();
        Instant earlier = now.minus(1, ChronoUnit.DAYS);

        assertThatThrownBy(() -> cartService.getOfferStatistics("offer-1", ItemAction.ADD, now, earlier))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Start date must be before end date");
    }
}
