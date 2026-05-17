package com.restaurant.controller;

import com.restaurant.dto.OrderResponse;
import com.restaurant.dto.PlaceOrderRequest;
import com.restaurant.dto.UpdateOrderStatusRequest;
import com.restaurant.entity.OrderStatus;
import com.restaurant.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for {@link com.restaurant.entity.RestaurantOrder} resources.
 *
 * <p>This is the primary entry point for the core workflow that demonstrates all three
 * OOP relationships:
 * <ol>
 *   <li>A request arrives at {@code POST /api/orders}.</li>
 *   <li>The controller validates the payload and delegates to {@link OrderService#placeOrder}.</li>
 *   <li>The service resolves independent entities (Association), builds the composed order
 *       (Composition), and handles all item subtypes uniformly (Inheritance/Polymorphism).</li>
 *   <li>The controller receives an {@link OrderResponse} and returns HTTP 201 Created.</li>
 * </ol>
 *
 * <p>Base path: {@code /api/orders}
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;

    // -----------------------------------------------------------------------
    // Core workflow endpoint
    // -----------------------------------------------------------------------

    /**
     * {@code POST /api/orders} — Place a new restaurant order.
     *
     * <p>This is the entry point for the primary OOP workflow. The controller validates
     * input and passes the entire DTO to the service layer — it does not inspect individual
     * fields or make any business decisions.
     *
     * <p>Example request:
     * <pre>{@code
     * POST /api/orders
     * {
     *   "customerId": 1,
     *   "customerNotes": "Table 7 — no gluten please",
     *   "items": [
     *     { "menuItemId": 2, "quantity": 1 },
     *     { "menuItemId": 5, "quantity": 3 }
     *   ]
     * }
     * }</pre>
     *
     * @param request validated inbound DTO
     * @return HTTP 201 with the saved order as {@link OrderResponse}
     */
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody PlaceOrderRequest request) {
        log.info("POST /api/orders — placing order for customerId={}", request.getCustomerId());
        OrderResponse response = orderService.placeOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // -----------------------------------------------------------------------
    // Read endpoints
    // -----------------------------------------------------------------------

    /**
     * {@code GET /api/orders} — List all orders.
     * Optionally filter by status: {@code GET /api/orders?status=PENDING}
     */
    @GetMapping
    public ResponseEntity<List<OrderResponse>> getOrders(
            @RequestParam(required = false) OrderStatus status) {
        List<OrderResponse> orders = (status != null)
                ? orderService.getOrdersByStatus(status)
                : orderService.getAllOrders();
        return ResponseEntity.ok(orders);
    }

    /**
     * {@code GET /api/orders/{id}} — Retrieve a single order with full item graph.
     */
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    /**
     * {@code GET /api/orders/customer/{customerId}} — List all orders for a customer.
     *
     * <p>Demonstrates Association: we query orders by a customer reference, but the
     * customer entity itself is not affected by this read operation.
     */
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<OrderResponse>> getOrdersByCustomer(
            @PathVariable Long customerId) {
        return ResponseEntity.ok(orderService.getOrdersByCustomer(customerId));
    }

    // -----------------------------------------------------------------------
    // Status management
    // -----------------------------------------------------------------------

    /**
     * {@code PATCH /api/orders/{id}/status} — Advance an order's lifecycle status.
     *
     * <p>Example: {@code {"status": "CONFIRMED"}}
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        log.info("PATCH /api/orders/{}/status — new status: {}", id, request.getStatus());
        return ResponseEntity.ok(orderService.updateOrderStatus(id, request));
    }

    /**
     * {@code PATCH /api/orders/{id}/cancel} — Cancel an active order.
     *
     * <p>Sets status to {@link OrderStatus#CANCELLED}. The order record and its
     * composed items are retained for audit. The Customer and MenuItems are unaffected.
     */
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable Long id) {
        log.info("PATCH /api/orders/{}/cancel", id);
        return ResponseEntity.ok(orderService.cancelOrder(id));
    }

    // -----------------------------------------------------------------------
    // Delete — demonstrates Composition lifecycle destruction
    // -----------------------------------------------------------------------

    /**
     * {@code DELETE /api/orders/{id}} — Permanently delete an order.
     *
     * <p><b>Composition in action</b>: deleting the order cascades to its
     * {@link com.restaurant.entity.OrderItem} children (they are destroyed with it).
     * The associated {@link com.restaurant.entity.Customer} and any referenced
     * {@link com.restaurant.entity.MenuItem}s remain safely in the database
     * (Association / Aggregation).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        log.info("DELETE /api/orders/{}", id);
        orderService.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }
}
