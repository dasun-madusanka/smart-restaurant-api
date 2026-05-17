package com.restaurant.dto;

import com.restaurant.entity.OrderItem;
import com.restaurant.entity.OrderStatus;
import com.restaurant.entity.RestaurantOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Outbound Data Transfer Object representing a confirmed order.
 *
 * <p>This DTO flattens the entity graph into a JSON-friendly structure, avoids
 * exposing JPA proxies directly, and prevents infinite recursion from bidirectional
 * relationships (e.g., {@code OrderItem → RestaurantOrder → OrderItem ...}).
 *
 * <p>It is assembled by the service layer (via {@link #from(RestaurantOrder)}) and
 * returned by the controller. Controllers never expose raw JPA entities.
 */
@Getter
@Setter
@NoArgsConstructor
public class OrderResponse {

    private Long orderId;
    private Long customerId;
    private String customerName;
    private OrderStatus status;
    private LocalDateTime placedAt;
    private LocalDateTime updatedAt;
    private String customerNotes;
    private BigDecimal orderTotal;
    private List<OrderItemResponse> items;

    // -----------------------------------------------------------------------
    // Static factory — the canonical way to build this DTO from an entity
    // -----------------------------------------------------------------------

    /**
     * Converts a {@link RestaurantOrder} entity graph into an {@code OrderResponse}.
     *
     * <p>This is a pure read operation — no mutations. The method navigates the
     * Composition (order → items) and the Association (order → customer,
     * item → menuItem) to assemble the flat DTO.
     *
     * @param order the saved order to represent; must not be {@code null}
     * @return a fully populated {@code OrderResponse}
     */
    public static OrderResponse from(RestaurantOrder order) {
        OrderResponse response = new OrderResponse();
        response.orderId = order.getId();
        response.customerId = order.getCustomer().getId();
        response.customerName = order.getCustomer().getFullName();
        response.status = order.getStatus();
        response.placedAt = order.getPlacedAt();
        response.updatedAt = order.getUpdatedAt();
        response.customerNotes = order.getCustomerNotes();
        response.orderTotal = order.calculateTotal();
        response.items = order.getItems().stream()
                .map(OrderItemResponse::from)
                .toList();
        return response;
    }

    // -----------------------------------------------------------------------
    // Nested DTO — represents one line item in the response
    // -----------------------------------------------------------------------

    /**
     * Represents a single {@link OrderItem} within an order response.
     *
     * <p>Surfaces the menu item details (name, type) alongside the snapshotted
     * unit price and computed subtotal, so clients have everything needed to
     * render an order receipt.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    public static class OrderItemResponse {

        private Long orderItemId;
        private Long menuItemId;
        /** Human-readable name from the referenced {@link com.restaurant.entity.MenuItem}. */
        private String menuItemName;
        /** Polymorphic type label ({@code "BEVERAGE"} or {@code "MAIN_COURSE"}). */
        private String menuItemType;
        private Integer quantity;
        /** Price snapshotted at the time the order was placed. */
        private BigDecimal unitPrice;
        /** {@code unitPrice × quantity} for this line. */
        private BigDecimal subtotal;

        /**
         * Converts an {@link OrderItem} into its DTO representation.
         *
         * <p>Notice the polymorphic call {@code item.getMenuItem().getItemType()} — the
         * caller does not know (or care) whether the item is a {@code Beverage} or a
         * {@code MainCourse}. The abstract method defined in {@link com.restaurant.entity.MenuItem}
         * dispatches to the correct override at runtime (classic polymorphism).
         *
         * @param item the order item to convert
         * @return a populated {@code OrderItemResponse}
         */
        public static OrderItemResponse from(OrderItem item) {
            OrderItemResponse dto = new OrderItemResponse();
            dto.orderItemId = item.getId();
            dto.menuItemId = item.getMenuItem().getId();
            dto.menuItemName = item.getMenuItem().getName();
            // Polymorphic dispatch — no instanceof or switch needed
            dto.menuItemType = item.getMenuItem().getItemType();
            dto.quantity = item.getQuantity();
            dto.unitPrice = item.getUnitPrice();
            dto.subtotal = item.getSubtotal();
            return dto;
        }
    }
}
