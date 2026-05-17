package com.restaurant.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * <b>OOP Principle: Association / Aggregation (Independent Lifecycle)</b>
 *
 * <p>{@code Customer} is a standalone, independent entity. It has no ownership dependency
 * on any order-related class. A customer can exist in the system with zero, one, or many
 * associated orders. Deleting all of a customer's orders does <em>not</em> delete the customer.
 *
 * <p>The relationship between {@code Customer} and {@link RestaurantOrder} is an
 * <b>aggregation</b>: {@code RestaurantOrder} holds a reference (foreign key) to a
 * {@code Customer}, but does not own it. If the order is deleted, the customer record
 * remains intact in the database.
 *
 * <h3>JPA mapping</h3>
 * <p>Mapped directly to the {@code customer} table with no cascade to order tables.
 */
@Entity
@Table(name = "customer",
        uniqueConstraints = @UniqueConstraint(name = "uc_customer_email", columnNames = "email"))
@Getter
@Setter
@NoArgsConstructor
public class Customer {

    /** Surrogate primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Customer's first name. Required. */
    @NotBlank(message = "First name must not be blank")
    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    /** Customer's last name. Required. */
    @NotBlank(message = "Last name must not be blank")
    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    /**
     * Contact email — unique across all customers, used for loyalty programmes
     * and order confirmation notifications.
     */
    @Email(message = "Email must be a valid address")
    @NotBlank(message = "Email must not be blank")
    @Column(nullable = false, length = 255)
    private String email;

    /** Optional contact phone number. */
    @Column(name = "phone_number", length = 30)
    private String phoneNumber;

    // -----------------------------------------------------------------------
    // Convenience constructor
    // -----------------------------------------------------------------------

    public Customer(String firstName, String lastName, String email, String phoneNumber) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phoneNumber = phoneNumber;
    }

    /** Returns the customer's full name, composed from first and last name. */
    public String getFullName() {
        return firstName + " " + lastName;
    }

    @Override
    public String toString() {
        return String.format("Customer{id=%d, name='%s', email='%s'}", id, getFullName(), email);
    }
}
