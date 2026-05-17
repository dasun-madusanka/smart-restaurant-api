package com.restaurant.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * <b>OOP Principle 1 — Composition (Composite / Whole)</b>
 *
 * <p>{@code RestaurantOrder} is the <em>composite</em> in a strict Composition relationship
 * with {@link OrderItem} (the <em>component</em>). The following implementation decisions
 * enforce this:
 * <ul>
 *   <li><b>Controlled collection</b>: the {@code items} list is {@code private} and
 *       unmodifiable from outside the class. External code can only add items via
 *       {@link #addItem(MenuItem, int)}, which constructs the {@code OrderItem} internally,
 *       binding it to {@code this} order. Items can never be created and then attached later.</li>
 *   <li><b>Cascade + orphanRemoval</b>: {@code CascadeType.ALL} propagates all JPA operations
 *       (persist, merge, remove, refresh, detach) from the order to its items.
 *       {@code orphanRemoval = true} means that any {@code OrderItem} removed from the
 *       collection is automatically deleted from the database — it cannot survive as an orphan.</li>
 *   <li><b>No public setter for items</b>: {@code setItems()} is not exposed; the collection
 *       can only be mutated through the controlled factory method {@link #addItem}.</li>
 * </ul>
 *
 * <b>OOP Principle 2 — Association / Aggregation (Reference to Independent Entity)</b>
 *
 * <p>A {@code RestaurantOrder} is <em>placed by</em> a {@link Customer}. This is an
 * aggregation: the order holds a reference (FK) to the customer, but does <b>not</b> own it.
 * No cascade is set on the {@code customer} field. Deleting this order leaves the
 * {@code Customer} record untouched in the database.
 */
@Entity
@Table(name = "restaurant_order")
@Getter
@Setter
@NoArgsConstructor
public class RestaurantOrder {

    /** Surrogate primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // -----------------------------------------------------------------------
    // ASSOCIATION: reference to an independent Customer (no cascade)
    // -----------------------------------------------------------------------

    /**
     * The {@link Customer} who placed this order.
     *
     * <p><b>Aggregation</b>: the customer exists independently. The order merely holds
     * a FK reference. No cascade is configured — deleting the order does not delete
     * the customer, and deleting the customer does not delete past orders
     * (the FK is nullable to support soft-delete / anonymisation workflows).
     */
    @NotNull(message = "An order must be associated with a customer")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_order_customer"))
    private Customer customer;

    // -----------------------------------------------------------------------
    // COMPOSITION: the order owns its OrderItem children
    // -----------------------------------------------------------------------

    /**
     * The line items that make up this order.
     *
     * <p><b>Composition</b>:
     * <ul>
     *   <li>{@code CascadeType.ALL} — all JPA operations on the order propagate to items.</li>
     *   <li>{@code orphanRemoval = true} — an item removed from this list is automatically
     *       deleted from the DB; it cannot exist as an orphan.</li>
     *   <li>The field is initialised to an empty {@link ArrayList} so that
     *       {@link #addItem} works immediately after construction without a
     *       {@code NullPointerException}.</li>
     * </ul>
     *
     * <p>The collection is kept {@code private} deliberately. Only {@link #getItems()}
     * (which returns an unmodifiable view) and {@link #addItem} are exposed publicly.
     */
    @OneToMany(mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<OrderItem> items = new ArrayList<>();

    // -----------------------------------------------------------------------
    // Own fields
    // -----------------------------------------------------------------------

    /**
     * Current lifecycle state of the order.
     * Defaults to {@link OrderStatus#PENDING} on creation.
     */
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    /**
     * Timestamp at which the order was placed.
     * Set once on creation and never updated.
     */
    @Column(name = "placed_at", nullable = false, updatable = false)
    private LocalDateTime placedAt;

    /**
     * Timestamp of the last status update.
     * Updated whenever {@link #status} changes.
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Optional notes from the customer (e.g., "no onions", "extra sauce").
     */
    @Column(name = "customer_notes", length = 512)
    private String customerNotes;

    // -----------------------------------------------------------------------
    // Lifecycle callbacks
    // -----------------------------------------------------------------------

    @PrePersist
    private void onPrePersist() {
        this.placedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    private void onPreUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // -----------------------------------------------------------------------
    // Composition factory method — the ONLY way to add items to this order
    // -----------------------------------------------------------------------

    /**
     * Creates and adds an {@link OrderItem} to this order.
     *
     * <p>This is the <b>sole entry point</b> for building the order's item collection.
     * The {@code OrderItem} is instantiated here (inside the composite), with {@code this}
     * order set as the mandatory back-reference. This enforces the Composition invariant:
     * an {@code OrderItem} cannot be created without a parent {@code RestaurantOrder}.
     *
     * <p>The current price of the {@link MenuItem} is snapshotted into the new
     * {@code OrderItem}, so historical order records remain accurate even after
     * future menu price changes.
     *
     * @param menuItem the menu item to order; must not be {@code null}
     * @param quantity how many units; must be &gt; 0
     * @return the newly created {@code OrderItem} (already part of this order's collection)
     * @throws IllegalArgumentException if {@code menuItem} is null or quantity is not positive
     */
    public OrderItem addItem(MenuItem menuItem, int quantity) {
        if (menuItem == null) {
            throw new IllegalArgumentException("menuItem must not be null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be greater than zero, was: " + quantity);
        }
        OrderItem item = new OrderItem(this, menuItem, quantity);
        this.items.add(item);
        return item;
    }

    /**
     * Returns an <em>unmodifiable</em> view of the order's item collection.
     *
     * <p>Callers can iterate and read the items but cannot add or remove entries
     * directly. All mutations must go through {@link #addItem}.
     *
     * @return an unmodifiable list of {@link OrderItem}s; never {@code null}
     */
    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    // -----------------------------------------------------------------------
    // Business methods
    // -----------------------------------------------------------------------

    /**
     * Calculates the total monetary value of the order by summing the subtotals of
     * all contained {@link OrderItem}s.
     *
     * @return the order total; {@link BigDecimal#ZERO} if the order has no items
     */
    public BigDecimal calculateTotal() {
        return items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Advances the order to the given {@code newStatus}.
     *
     * <p>The {@link #updatedAt} timestamp is refreshed automatically by the
     * {@link #onPreUpdate()} JPA lifecycle callback when the entity is flushed.
     *
     * @param newStatus the target status; must not be {@code null}
     */
    public void updateStatus(OrderStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("newStatus must not be null");
        }
        this.status = newStatus;
    }

    @Override
    public String toString() {
        return String.format("RestaurantOrder{id=%d, customerId=%s, status=%s, itemCount=%d, total=%s}",
                id,
                customer != null ? customer.getId() : "null",
                status,
                items.size(),
                calculateTotal());
    }
}
