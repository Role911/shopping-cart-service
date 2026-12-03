package com.retail.cart.dto;

import com.retail.cart.model.ItemAction;
import com.retail.cart.model.Price;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "Request payload for adding an item to the shopping cart")
public class AddItemRequest {

    @NotBlank(message = "Offer ID is mandatory and cannot be blank")
    @Schema(description = "Unique identifier of the offer from Product Catalog", example = "offer-phillips-tv-55")
    private String offerId;

    @NotNull(message = "Action is mandatory (ADD, MODIFY, DELETE)")
    @Schema(description = "Action performed on the offer", example = "ADD")
    private ItemAction action;

    @NotEmpty(message = "Each item must have at least one price")
    @Schema(description = "List of prices associated with this item (minimum 1)")
    private List<@NotNull(message = "Price element cannot be null") @Valid Price> prices;
}
