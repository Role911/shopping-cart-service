package com.retail.cart.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type",
        visible = true
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = OneTimePrice.class, name = "ONE_TIME"),
        @JsonSubTypes.Type(value = RecurringPrice.class, name = "RECURRING")
})
@Schema(
        description = "Polymorphic price model (ONE_TIME or RECURRING)",
        discriminatorProperty = "type",
        discriminatorMapping = {
                @DiscriminatorMapping(value = "ONE_TIME", schema = OneTimePrice.class),
                @DiscriminatorMapping(value = "RECURRING", schema = RecurringPrice.class)
        },
        subTypes = {OneTimePrice.class, RecurringPrice.class}
)
public abstract class Price {

    @NotNull(message = "Price value is mandatory")
    @DecimalMin(value = "0.0", inclusive = true, message = "Price value cannot be negative")
    @Schema(description = "Monetary amount", example = "49.99")
    private BigDecimal value;
}
