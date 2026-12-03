package com.retail.cart.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Recurring subscription price")
public class RecurringPrice extends Price {

    @NotNull(message = "Recurrence count is mandatory")
    @Min(value = 1, message = "Recurrence count must be at least 1")
    @Schema(description = "Number of billing cycles", example = "12")
    private Integer recurrenceCount;

    @NotNull(message = "Recurrence unit is mandatory (DAYS, WEEKS, MONTHS, YEARS)")
    @Schema(description = "Time unit for recurrence", example = "MONTHS")
    private RecurrenceUnit recurrenceUnit;
}
