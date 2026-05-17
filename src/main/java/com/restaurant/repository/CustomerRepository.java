package com.restaurant.repository;

import com.restaurant.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for the {@link Customer} entity.
 *
 * <p>Because {@code Customer} is an <em>independent</em> entity (the "aggregated" side of
 * the aggregation with {@link com.restaurant.entity.RestaurantOrder}), it has its own
 * repository. The service layer loads customers from here and passes the managed entity
 * reference into new orders — which is precisely what makes the relationship an
 * aggregation rather than a composition.
 */
@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /**
     * Looks up a customer by their unique email address.
     *
     * @param email the email to search for
     * @return an {@link Optional} containing the customer, or empty if not found
     */
    Optional<Customer> findByEmail(String email);

    /**
     * Checks whether a customer with the given email already exists.
     *
     * @param email the email to check
     * @return {@code true} if a customer with this email is registered
     */
    boolean existsByEmail(String email);
}
