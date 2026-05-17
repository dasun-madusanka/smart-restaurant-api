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
 * <p>{@code MainCourse} is a concrete specialisation of {@link MenuItem} that represents
 * solid food items served as primary dishes (pastas, grills, rice dishes, salads, etc.).
 *
 * <p>It inherits the shared menu contract from the abstract parent and adds:
 * <ul>
 *   <li>{@link #cuisineType} — the culinary style (e.g., {@code "Italian"}, {@code "Thai"}).</li>
 *   <li>{@link #calories} — approximate caloric content for nutritional transparency.</li>
 *   <li>{@link #vegetarian} — dietary flag for menu filtering.</li>
 * </ul>
 *
 * <p>{@link #getItemType()} fulfils the polymorphic contract and returns {@code "MAIN_COURSE"},
 * enabling type-safe polymorphism without enums or {@code instanceof} branching in client code.
 *
 * <h3>JPA mapping</h3>
 * <p>Mapped to the {@code main_course} table, joined to {@code menu_item} on the shared PK.
 */
@Entity
@Table(name = "main_course")
@Getter
@Setter
@NoArgsConstructor
public class MainCourse extends MenuItem {

    /**
     * The culinary tradition or cuisine style of this dish.
     * Free-text (e.g., "Italian", "Mediterranean", "Sri Lankan").
     */
    @Column(name = "cuisine_type", length = 100)
    private String cuisineType;

    /**
     * Approximate caloric content of a single serving, in kilocalories.
     * Must be a positive integer when provided.
     */
    @Positive(message = "Calories must be greater than zero")
    @Column
    private Integer calories;

    /**
     * Indicates whether this dish qualifies as vegetarian.
     * Defaults to {@code false}; set explicitly when creating plant-based items.
     */
    @Column(nullable = false)
    private boolean vegetarian = false;

    // -----------------------------------------------------------------------
    // Constructors
    // -----------------------------------------------------------------------

    /**
     * Full constructor used by the service layer when creating a new main-course item.
     *
     * @param name        menu display name
     * @param price       selling price
     * @param description optional description
     * @param cuisineType culinary style label
     * @param calories    approximate calories per serving
     * @param vegetarian  {@code true} if the dish contains no meat or fish
     */
    public MainCourse(String name, BigDecimal price, String description,
                      String cuisineType, Integer calories, boolean vegetarian) {
        super(name, price, description);
        this.cuisineType = cuisineType;
        this.calories = calories;
        this.vegetarian = vegetarian;
    }

    // -----------------------------------------------------------------------
    // Polymorphic type discriminator (overrides abstract method in MenuItem)
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     *
     * <p>Returns {@code "MAIN_COURSE"}, identifying this branch of the hierarchy.
     */
    @Override
    public String getItemType() {
        return "MAIN_COURSE";
    }
}
