package com.restaurant.entity;

/**
 * Represents the lifecycle states of a {@link RestaurantOrder}.
 *
 * <p>Note: This enum models <em>order status</em>, which is a finite state machine concern,
 * not a type-hierarchy concern. Using an enum here is correct OOP design. This is
 * intentionally different from the {@link MenuItem} hierarchy, where structural inheritance
 * ({@code extends}) is used because {@code Beverage} and {@code MainCourse} each carry
 * their own distinct fields and behaviour.
 *
 * <p>Allowed transitions:
 * <pre>
 *   PENDING → CONFIRMED → PREPARING → READY → DELIVERED
 *                ↓
 *            CANCELLED
 * </pre>
 */
public enum OrderStatus {

    /**
     * Order has been received but not yet confirmed by staff.
     * Initial state for all new orders.
     */
    PENDING,

    /**
     * Staff have accepted the order and it is queued for the kitchen.
     */
    CONFIRMED,

    /**
     * The kitchen is actively preparing the order.
     */
    PREPARING,

    /**
     * All items are ready and the order is awaiting pick-up or table delivery.
     */
    READY,

    /**
     * The order has been delivered to the customer. Terminal success state.
     */
    DELIVERED,

    /**
     * The order was cancelled before delivery. Terminal failure state.
     * When an order reaches this state, its {@link OrderItem}s remain in the database
     * for audit purposes until the order record itself is deleted.
     */
    CANCELLED
}
