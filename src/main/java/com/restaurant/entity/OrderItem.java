package com.restaurant.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * <b>OOP Principle: Composition (Component / Part)</b>
 *
 * <p>{@code OrderItem} is the <em>component</em> in a Composition relationship with
 * {@link RestaurantOrder} (the <em>composite</em>). An {@code OrderItem} has no
 * independent meaning or existence outside of its owning order:
 * <ul>
 *   <li>It is always created <em>through</em> the owning {@link RestaurantOrder}
 *       via {@link RestaurantOrder#addItem(MenuItem, int)}.</li>
 *   <li>It is cascade-deleted when its parent {@link RestaurantOrder} is deleted
 *       ({@code CascadeType.ALL} + {@code orphanRemoval = true} on the parent side).</li>
 *   <li>It holds a non-null {@code @ManyToOne} back-reference to its parent order.</li>
 * </ul>
 *
 * <b>OOP Principle: Association (Reference to Independent Entity)</b>
 *
 * <p>At the same time, {@code OrderItem} holds an <em>association</em> to a {@link MenuItem}.
 * The {@code MenuItem} is an independent entity fetched from the database and merely referenced
 * here. If this {@code OrderItem} (or its parent order) is deleted, the referenced
 * {@code MenuItem} is <b>not</b> affected — there is no cascade on the {@code menuItem} field.
 *
 * <p>The unit price ({@link #unitPrice}) is <em>snapshotted</em> at order placement time.
 * This preserves the historical record of what the customer actually paid, even if the
 * menu price changes later.
 */
@Entity
@Table(name = "order_item")
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {

    /** Surrogate primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // -----------------------------------------------------------------------
    // COMPOSITION: mandatory back-reference to the owning RestaurantOrder
    // -----------------------------------------------------------------------

    /**
     * The {@link RestaurantOrder} that owns this item.
     *
     * <p><b>Composition</b>: this reference is mandatory ({@code nullable = false}).
     * An {@code OrderItem} cannot exist without a parent order. The cascade on the
     * parent side ensures this item is destroyed when the order is destroyed.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_order_item_order"))
    private RestaurantOrder order;

    // -----------------------------------------------------------------------
    // ASSOCIATION: reference to an independent MenuItem (no cascade)
    // -----------------------------------------------------------------------

    /**
     * The {@link MenuItem} that this line item refers to.
     *
     * <p><b>Association</b>: the {@code MenuItem} is fetched from the database by the
     * service layer and passed in from outside. No cascade is set here; deleting this
     * {@code OrderItem} does <em>not</em> delete the {@code MenuItem}.
     *
     * <p>Using {@code FetchType.LAZY} avoids loading the full menu-item graph unless
     * it is actually accessed.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "menu_item_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_order_item_menu_item"))
    private MenuItem menuItem;

    // -----------------------------------------------------------------------
    // Own fields
    // -----------------------------------------------------------------------

    /**
     * Number of units of {@link #menuItem} in this line.
     * Must be at least 1.
     */
    @NotNull
    @Positive(message = "Quantity must be at least 1")
    @Column(nullable = false)
    private Integer quantity;

    /**
     * Price per unit at the <em>time the order was placed</em>.
     *
     * <p>Snapshotted from {@link MenuItem#getPrice()} when the item is added to the order.
     * This value is immutable after creation: future price changes do not alter historical orders.
     */
    @NotNull
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    // -----------------------------------------------------------------------
    // Package-private constructor — enforces creation through RestaurantOrder
    // -----------------------------------------------------------------------

    /**
     * Creates an {@code OrderItem} linking a menu item to its owning order.
     *
     * <p>This constructor is intentionally package-private. Client code should never
     * instantiate {@code OrderItem} directly; it must go through
     * {@link RestaurantOrder#addItem(MenuItem, int)}, which sets the back-reference
     * and enforces the composition invariant.
     *
     * @param order    the owning order (must not be {@code null})
     * @param menuItem the menu item being ordered (must not be {@code null})
     * @param quantity number of units (must be &gt; 0)
     */
    OrderItem(RestaurantOrder order, MenuItem menuItem, int quantity) {
        this.order = order;
        this.menuItem = menuItem;
        this.quantity = quantity;
        // Snapshot the current price to preserve historical accuracy
        this.unitPrice = menuItem.getPrice();
    }

    // -----------------------------------------------------------------------
    // Computed value
    // -----------------------------------------------------------------------

    /**
     * Calculates the subtotal for this line: {@code unitPrice × quantity}.
     *
     * @return the line-level total, never {@code null}
     */
    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    @Override
    public String toString() {
        return String.format("OrderItem{id=%d, menuItemId=%s, quantity=%d, unitPrice=%s}",
                id,
                menuItem != null ? menuItem.getId() : "null",
                quantity,
                unitPrice);
    }
}
