package com.restaurant.service;

import com.restaurant.dto.OrderResponse;
import com.restaurant.dto.PlaceOrderRequest;
import com.restaurant.dto.UpdateOrderStatusRequest;
import com.restaurant.entity.Customer;
import com.restaurant.entity.MenuItem;
import com.restaurant.entity.OrderStatus;
import com.restaurant.entity.RestaurantOrder;
import com.restaurant.exception.BusinessRuleException;
import com.restaurant.exception.ResourceNotFoundException;
import com.restaurant.repository.CustomerRepository;
import com.restaurant.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service layer for the core "Place Order" workflow.
 *
 * <p>This class is the architectural centrepiece of the system. Its implementation
 * explicitly demonstrates all three required OOP relationships in a single, coherent
 * transaction:
 *
 * <h3>Step 1 — Association (look up independent entities)</h3>
 * <p>The service fetches {@link Customer} via {@link CustomerRepository} and each
 * {@link MenuItem} via {@link MenuService}. These entities have independent lifecycles.
 * The order does <em>not</em> own them; it merely references them.
 *
 * <h3>Step 2 — Composition (build the order and its items)</h3>
 * <p>The service creates a {@link RestaurantOrder} and populates it exclusively through
 * {@link RestaurantOrder#addItem(MenuItem, int)}. This factory method constructs
 * {@link com.restaurant.entity.OrderItem} instances <em>inside</em> the order, setting the
 * mandatory back-reference. The {@code OrderItem} objects cannot exist outside the order.
 *
 * <h3>Step 3 — Inheritance / Polymorphism (transparent item handling)</h3>
 * <p>The service never asks "is this a Beverage or a MainCourse?". It calls
 * {@link RestaurantOrder#addItem(MenuItem, int)} passing any {@code MenuItem} subtype.
 * The price snapshot, the type label, and any other subtype-specific data flow through
 * the polymorphic interface automatically.
 *
 * <h3>Step 4 — Persistence</h3>
 * <p>A single {@link OrderRepository#save(Object)} call persists the order and, via
 * {@code CascadeType.ALL}, all of its composed {@code OrderItem} children — no
 * separate repository call for items is needed.
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final MenuService menuService;

    // -----------------------------------------------------------------------
    // Core workflow: Place an order
    // -----------------------------------------------------------------------

    /**
     * Places a new order for the specified customer.
     *
     * <p>This method is the canonical demonstration of the required OOP workflow:
     *
     * <ol>
     *   <li><b>Association</b> — resolve the {@link Customer} and each {@link MenuItem}
     *       from their respective repositories. These are independent entities; they are
     *       "passed in from the outside" as required.</li>
     *   <li><b>Composition</b> — create a new {@link RestaurantOrder} and populate it
     *       via {@link RestaurantOrder#addItem}, which constructs {@code OrderItem}
     *       instances <em>inside</em> the composite, enforcing the ownership invariant.</li>
     *   <li><b>Polymorphism</b> — {@code addItem} accepts any {@code MenuItem} subtype.
     *       The price is snapshotted via the inherited {@code getPrice()} method without
     *       any type-checking in this method.</li>
     *   <li><b>Cascade save</b> — {@code orderRepository.save(order)} persists the order
     *       and all composed items in one shot.</li>
     * </ol>
     *
     * @param request the inbound DTO specifying customer ID, item IDs, and quantities
     * @return the persisted order as an {@link OrderResponse}
     * @throws ResourceNotFoundException if the customer or any menu item is not found
     * @throws BusinessRuleException     if any requested menu item is currently unavailable
     */
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        log.debug("Placing order for customerId={}, itemCount={}",
                request.getCustomerId(), request.getItems().size());

        // ── Step 1: Association — fetch independent Customer entity ──────────
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer", request.getCustomerId()));

        // ── Step 2: Composition — create the RestaurantOrder (the composite) ─
        RestaurantOrder order = new RestaurantOrder();
        order.setCustomer(customer);            // association: order references customer
        order.setCustomerNotes(request.getCustomerNotes());
        order.setStatus(OrderStatus.PENDING);

        // ── Step 3: Composition + Polymorphism — add items via the composite ─
        for (PlaceOrderRequest.OrderItemRequest itemRequest : request.getItems()) {

            // Association — resolve each MenuItem independently (no cascade to menu)
            // Polymorphism — findAvailableOrThrow returns a MenuItem reference whose
            //                concrete type may be Beverage or MainCourse; we don't care
            MenuItem menuItem = menuService.findAvailableOrThrow(itemRequest.getMenuItemId());

            // Composition — addItem() creates OrderItem INSIDE the order.
            // The OrderItem cannot be constructed by any other means from outside this package.
            order.addItem(menuItem, itemRequest.getQuantity());
        }

        // ── Step 4: Persist — one save cascades to all composed OrderItems ───
        RestaurantOrder savedOrder = orderRepository.save(order);

        log.info("Order placed: id={}, customerId={}, items={}, total={}",
                savedOrder.getId(),
                customer.getId(),
                savedOrder.getItems().size(),
                savedOrder.calculateTotal());

        return OrderResponse.from(savedOrder);
    }

    // -----------------------------------------------------------------------
    // Read operations
    // -----------------------------------------------------------------------

    /**
     * Retrieves a single order with its full item graph eager-loaded.
     *
     * @param id the order's primary key
     * @return the order response DTO
     * @throws ResourceNotFoundException if the order does not exist
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        RestaurantOrder order = orderRepository.findByIdWithItemsAndCustomer(id)
                .orElseThrow(() -> new ResourceNotFoundException("RestaurantOrder", id));
        return OrderResponse.from(order);
    }

    /**
     * Returns all orders in the system, most recent first.
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(OrderResponse::from)
                .toList();
    }

    /**
     * Returns all orders placed by a specific customer.
     *
     * @param customerId the customer's primary key
     * @return the customer's orders, newest first
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer", customerId);
        }
        return orderRepository.findByCustomerIdOrderByPlacedAtDesc(customerId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    /**
     * Returns all orders currently in a given status.
     *
     * @param status the status to filter by
     * @return orders in that status, oldest first (kitchen queue order)
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatusOrderByPlacedAtAsc(status).stream()
                .map(OrderResponse::from)
                .toList();
    }

    // -----------------------------------------------------------------------
    // Status update
    // -----------------------------------------------------------------------

    /**
     * Advances an order to a new lifecycle status.
     *
     * <p>Validates that the transition is logical (e.g., a DELIVERED order cannot
     * go back to PENDING). The update is persisted automatically at the end of the
     * transaction via the dirty-checking mechanism.
     *
     * @param id      the order's primary key
     * @param request the desired new status
     * @return the updated order response
     * @throws ResourceNotFoundException if the order is not found
     * @throws BusinessRuleException     if the transition is not permitted
     */
    public OrderResponse updateOrderStatus(Long id, UpdateOrderStatusRequest request) {
        RestaurantOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RestaurantOrder", id));

        validateStatusTransition(order.getStatus(), request.getStatus());
        order.updateStatus(request.getStatus());

        log.info("Order {} status updated: {} → {}", id, order.getStatus(), request.getStatus());
        return OrderResponse.from(orderRepository.save(order));
    }

    // -----------------------------------------------------------------------
    // Cancel / Delete — demonstrates Composition lifecycle
    // -----------------------------------------------------------------------

    /**
     * Cancels an order by setting its status to {@link OrderStatus#CANCELLED}.
     *
     * <p>The order record is retained in the database for audit purposes.
     * All composed {@link com.restaurant.entity.OrderItem}s remain attached to the order;
     * the referenced {@link Customer} and {@link MenuItem} entities are completely unaffected —
     * demonstrating the independence of the associated entities.
     *
     * @param id the order to cancel
     */
    public OrderResponse cancelOrder(Long id) {
        RestaurantOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RestaurantOrder", id));

        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new BusinessRuleException("A delivered order cannot be cancelled");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BusinessRuleException("Order " + id + " is already cancelled");
        }

        order.updateStatus(OrderStatus.CANCELLED);
        return OrderResponse.from(orderRepository.save(order));
    }

    /**
     * Permanently deletes an order and all of its composed {@link com.restaurant.entity.OrderItem}s.
     *
     * <p><b>Composition in action</b>: calling {@code orderRepository.delete(order)}
     * triggers {@code CascadeType.ALL}, which removes the order's {@code OrderItem} children
     * from the database automatically. No separate deletion of items is needed.
     *
     * <p><b>Association preserved</b>: the referenced {@link Customer} and any
     * {@link MenuItem}s remain in the database, unaffected by this deletion.
     *
     * @param id the order to permanently remove
     */
    public void deleteOrder(Long id) {
        RestaurantOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RestaurantOrder", id));

        orderRepository.delete(order);
        // CascadeType.ALL ensures all OrderItems are deleted here — Customer and MenuItems are NOT.
        log.info("Order deleted: id={}. Associated Customer and MenuItems remain intact.", id);
    }

    // -----------------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------------

    /**
     * Guards against invalid status transitions.
     *
     * <p>Terminal states ({@code DELIVERED}, {@code CANCELLED}) cannot transition to
     * any other state. This keeps the order lifecycle model consistent.
     */
    private void validateStatusTransition(OrderStatus current, OrderStatus next) {
        if (current == OrderStatus.DELIVERED || current == OrderStatus.CANCELLED) {
            throw new BusinessRuleException(
                    "Cannot change status of a " + current + " order to " + next);
        }
        if (current == next) {
            throw new BusinessRuleException(
                    "Order is already in status: " + current);
        }
    }
}
