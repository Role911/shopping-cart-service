package com.retail.cart.controller;

import com.retail.cart.dto.AddItemRequest;
import com.retail.cart.dto.CartResponse;
import com.retail.cart.dto.SalesStatResponse;
import com.retail.cart.model.ItemAction;
import com.retail.cart.service.ShoppingCartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/carts")
@RequiredArgsConstructor
@Tag(name = "Shopping Cart", description = "Operations for customer shopping carts and offer statistics")
public class ShoppingCartController {

    private final ShoppingCartService cartService;

    @GetMapping("/{customerId}")
    @Operation(summary = "Get customer cart", description = "Retrieves the current shopping cart content for a specific customer.")
    public ResponseEntity<CartResponse> getCart(@PathVariable String customerId) {
        return ResponseEntity.ok(CartResponse.from(cartService.getCart(customerId)));
    }

    @PostMapping("/{customerId}/items")
    @Operation(summary = "Add item(s) to cart", description = "Adds one or more offer items with their prices to the customer's cart.")
    public ResponseEntity<CartResponse> addItems(
            @PathVariable String customerId,
            @RequestBody @NotEmpty(message = "Items list cannot be empty") List<@NotNull(message = "Item element cannot be null") @Valid AddItemRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CartResponse.from(cartService.addItems(customerId, requests)));
    }

    @DeleteMapping("/{customerId}/items/{itemId}")
    @Operation(summary = "Remove item from cart", description = "Removes a specific line item from the customer's cart by itemId.")
    public ResponseEntity<CartResponse> removeItem(
            @PathVariable String customerId,
            @PathVariable String itemId) {
        return ResponseEntity.ok(CartResponse.from(cartService.removeItem(customerId, itemId)));
    }

    @DeleteMapping("/{customerId}")
    @Operation(summary = "Evict cart", description = "Deletes the entire shopping cart for a specific customer.")
    public ResponseEntity<Void> evictCart(@PathVariable String customerId) {
        cartService.evictCart(customerId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/statistics")
    @Operation(summary = "Get offer statistics", description = "Returns how many offers of a specific ID and action were sold within a given time range.")
    public ResponseEntity<SalesStatResponse> getStatistics(
            @Parameter(example = "offer-phillips-tv-55") @RequestParam String offerId,
            @Parameter(example = "ADD") @RequestParam ItemAction action,
            @Parameter(example = "2026-01-01T00:00:00Z") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @Parameter(example = "2026-12-31T23:59:59Z") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {

        long count = cartService.getOfferStatistics(offerId, action, start, end);
        return ResponseEntity.ok(new SalesStatResponse(offerId, action, start, end, count));
    }
}
