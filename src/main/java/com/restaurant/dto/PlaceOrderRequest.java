package com.restaurant.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Inbound Data Transfer Object for the "place order" endpoint.
 *
 * <p>Carries only the data the client needs to supply: who is ordering
 * ({@link #customerId}) and what they want ({@link #items}). The service layer
 * is responsible for resolving these IDs to managed JPA entities before
 * constructing the {@link com.restaurant.entity.RestaurantOrder}.
 *
 * <p>Using a DTO (rather than accepting the entity directly) keeps the HTTP
 * contract decoupled from the persistence model and prevents mass-assignment
 * vulnerabilities.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PlaceOrderRequest {

    /**
     * ID of the {@link com.restaurant.entity.Customer} placing the order.
     * The service layer will verify this customer exists before proceeding.
     */
    @NotNull(message = "customerId is required")
    private Long customerId;

    /**
     * One or more line items describing what the customer wants.
     * At least one item is required to constitute a valid order.
     */
    @NotEmpty(message = "An order must contain at least one item")
    @Valid
    private List<OrderItemRequest> items;

    /**
     * Optional free-text notes the customer wants the kitchen to see.
     */
    private String customerNotes;

    // -----------------------------------------------------------------------
    // Nested DTO — represents a single line in the order request
    // -----------------------------------------------------------------------

    /**
     * Describes one line in the order: which menu item and how many units.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemRequest {

        /**
         * ID of the {@link com.restaurant.entity.MenuItem} being ordered.
         * The service layer will verify this item exists and is available.
         */
        @NotNull(message = "menuItemId is required for each order item")
        private Long menuItemId;

        /**
         * Number of units of the menu item to order. Must be at least 1.
         */
        @NotNull(message = "quantity is required for each order item")
        @Positive(message = "quantity must be greater than zero")
        private Integer quantity;
    }
}
