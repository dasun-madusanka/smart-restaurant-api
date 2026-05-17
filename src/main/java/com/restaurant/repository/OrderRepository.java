package com.restaurant.repository;

import com.restaurant.entity.OrderStatus;
import com.restaurant.entity.RestaurantOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link RestaurantOrder}.
 *
 * <p>Because {@code RestaurantOrder} is the <em>composite</em> in the Composition
 * relationship with {@link com.restaurant.entity.OrderItem}, saving and deleting via
 * this repository automatically cascades to the owned items. No separate
 * {@code OrderItemRepository} is needed — nor should one exist, as {@code OrderItem}
 * has no independent lifecycle.
 */
@Repository
public interface OrderRepository extends JpaRepository<RestaurantOrder, Long> {

    /**
     * Retrieves all orders placed by a specific customer, ordered most-recent first.
     *
     * @param customerId the ID of the customer
     * @return list of the customer's orders
     */
    List<RestaurantOrder> findByCustomerIdOrderByPlacedAtDesc(Long customerId);

    /**
     * Retrieves all orders currently in a given status.
     *
     * @param status the target lifecycle state
     * @return orders in that status, ordered oldest first (kitchen priority)
     */
    List<RestaurantOrder> findByStatusOrderByPlacedAtAsc(OrderStatus status);

    /**
     * Eagerly fetches an order together with its items and the associated customer
     * in a single SQL query, avoiding N+1 problems when the full order graph is needed.
     *
     * <p>Note: this loads the {@code MenuItem} references lazily; a second fetch join
     * on {@code oi.menuItem} would cause a Cartesian product for multi-item orders
     * and is intentionally avoided here.
     *
     * @param id the order ID
     * @return the fully loaded order, or empty if not found
     */
    @Query("""
            SELECT DISTINCT o
              FROM RestaurantOrder o
              JOIN FETCH o.customer
              LEFT JOIN FETCH o.items oi
             WHERE o.id = :id
            """)
    Optional<RestaurantOrder> findByIdWithItemsAndCustomer(@Param("id") Long id);

    /**
     * Returns all orders placed within a given date/time window.
     *
     * @param from start of the window (inclusive)
     * @param to   end of the window (inclusive)
     * @return orders placed between {@code from} and {@code to}
     */
    List<RestaurantOrder> findByPlacedAtBetween(LocalDateTime from, LocalDateTime to);

    /**
     * Counts orders for a specific customer in a given status.
     * Useful for business rules (e.g., limit concurrent PENDING orders per customer).
     *
     * @param customerId the customer's ID
     * @param status     the status to count
     * @return number of matching orders
     */
    long countByCustomerIdAndStatus(Long customerId, OrderStatus status);
}
