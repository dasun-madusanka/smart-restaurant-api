package com.restaurant.repository;

import com.restaurant.entity.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the {@link MenuItem} type hierarchy.
 *
 * <p>Because JPA's JOINED inheritance strategy stores the discriminator in the
 * {@code menu_item} table, this single repository can query and return all subtypes
 * ({@link com.restaurant.entity.Beverage}, {@link com.restaurant.entity.MainCourse})
 * polymorphically. The concrete runtime type is preserved by Hibernate.
 *
 * <p>{@code MenuItem} is an independent entity. It is referenced by
 * {@link com.restaurant.entity.OrderItem} via an association (FK) with no cascade,
 * so fetching or deleting an order never affects the menu.
 */
@Repository
public interface MenuRepository extends JpaRepository<MenuItem, Long> {

    /**
     * Returns all menu items that are currently marked as available.
     *
     * @return list of available items, potentially of mixed subtypes
     */
    List<MenuItem> findByAvailableTrue();

    /**
     * Returns all menu items whose name contains the given string, case-insensitively.
     *
     * @param name substring to search for
     * @return matching items across all subtypes
     */
    List<MenuItem> findByNameContainingIgnoreCase(String name);

    /**
     * Finds all available items that belong to the given concrete subtype, identified by
     * the DTYPE column written by Hibernate's JOINED strategy.
     *
     * <p>The {@code TYPE(m)} JPQL function returns the entity class, so the comparison
     * must use the simple entity name (e.g., {@code "Beverage"}, {@code "MainCourse"}).
     *
     * @param typeName the simple entity class name of the desired subtype
     * @return available items of that type
     */
    @Query("SELECT m FROM MenuItem m WHERE TYPE(m) = :#{T(com.restaurant.entity.MenuItem)}" +
            " AND m.available = true")
    List<MenuItem> findAvailableByType(String typeName);
}
