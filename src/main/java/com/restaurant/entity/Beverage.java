package com.restaurant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * <b>OOP Principle: Inheritance (Concrete Subclass)</b>
 *
 * <p>{@code Beverage} is a concrete specialisation of {@link MenuItem} that represents
 * all drinkable items on the restaurant menu (soft drinks, hot beverages, alcoholic drinks,
 * fresh juices, etc.).
 *
 * <p>It inherits the common contract ({@code name}, {@code price}, {@code description},
 * {@code available}) from the abstract parent and extends it with:
 * <ul>
 *   <li>{@link #volumeMl} — the serving size in millilitres.</li>
 *   <li>{@link #caffeinated} — whether the drink contains caffeine (useful for allergy/health filters).</li>
 * </ul>
 *
 * <p>{@link #getItemType()} fulfils the polymorphic contract declared in {@link MenuItem}
 * and returns the stable label {@code "BEVERAGE"}, making the type discoverable at runtime
 * without any {@code instanceof} checks or enum switches.
 *
 * <h3>JPA mapping</h3>
 * <p>Mapped to the {@code beverage} table, which is joined to {@code menu_item} on the
 * shared primary key (JOINED inheritance strategy).
 */
@Entity
@Table(name = "beverage")
@Getter
@Setter
@NoArgsConstructor
public class Beverage extends MenuItem {

    /**
     * Serving volume in millilitres (e.g., 250 for a small glass, 500 for a large bottle).
     * Must be a positive integer when provided.
     */
    @Positive(message = "Volume must be greater than zero")
    @Column(name = "volume_ml")
    private Integer volumeMl;

    /**
     * Indicates whether the beverage contains caffeine.
     * Defaults to {@code false}; explicitly set to {@code true} for coffee, tea, energy drinks, etc.
     */
    @Column(nullable = false)
    private boolean caffeinated = false;

    // -----------------------------------------------------------------------
    // Constructors
    // -----------------------------------------------------------------------

    /**
     * Full constructor used by the service layer when creating a new beverage.
     *
     * @param name        menu display name
     * @param price       selling price
     * @param description optional description
     * @param volumeMl    serving size in millilitres
     * @param caffeinated {@code true} if the drink contains caffeine
     */
    public Beverage(String name, BigDecimal price, String description,
                    Integer volumeMl, boolean caffeinated) {
        super(name, price, description);
        this.volumeMl = volumeMl;
        this.caffeinated = caffeinated;
    }

    // -----------------------------------------------------------------------
    // Polymorphic type discriminator (overrides abstract method in MenuItem)
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     *
     * <p>Returns {@code "BEVERAGE"}, uniquely identifying this branch of the hierarchy.
     * No enum required — the class structure itself encodes the type information.
     */
    @Override
    public String getItemType() {
        return "BEVERAGE";
    }
}
