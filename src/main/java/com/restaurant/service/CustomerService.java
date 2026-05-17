package com.restaurant.service;

import com.restaurant.dto.CustomerDto.CustomerRequest;
import com.restaurant.dto.CustomerDto.CustomerResponse;
import com.restaurant.entity.Customer;
import com.restaurant.exception.BusinessRuleException;
import com.restaurant.exception.ResourceNotFoundException;
import com.restaurant.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service layer for {@link Customer} management.
 *
 * <p>{@code Customer} is an independent entity (the "aggregated" side of the order-customer
 * relationship). Operations here do not touch order data — the two lifecycles are truly
 * independent, which is the defining characteristic of aggregation.
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class CustomerService {

    private final CustomerRepository customerRepository;

    // -----------------------------------------------------------------------
    // Create
    // -----------------------------------------------------------------------

    /**
     * Registers a new customer.
     *
     * @param request inbound registration data
     * @return the saved customer as a response DTO
     * @throws BusinessRuleException if the email is already registered
     */
    public CustomerResponse registerCustomer(CustomerRequest request) {
        log.debug("Registering new customer with email: {}", request.getEmail());

        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new BusinessRuleException(
                    "A customer with email '" + request.getEmail() + "' already exists");
        }

        Customer customer = new Customer(
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                request.getPhoneNumber()
        );

        Customer saved = customerRepository.save(customer);
        log.info("Customer registered: id={}, email={}", saved.getId(), saved.getEmail());
        return CustomerResponse.from(saved);
    }

    // -----------------------------------------------------------------------
    // Read
    // -----------------------------------------------------------------------

    /**
     * Retrieves a customer by ID.
     *
     * @param id the customer's primary key
     * @return the customer response DTO
     * @throws ResourceNotFoundException if no customer with that ID exists
     */
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {
        Customer customer = findOrThrow(id);
        return CustomerResponse.from(customer);
    }

    /**
     * Returns all registered customers.
     */
    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {
        return customerRepository.findAll().stream()
                .map(CustomerResponse::from)
                .toList();
    }

    // -----------------------------------------------------------------------
    // Update
    // -----------------------------------------------------------------------

    /**
     * Updates mutable fields of an existing customer.
     *
     * @param id      the customer to update
     * @param request new field values
     * @return the updated customer response DTO
     */
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = findOrThrow(id);

        // If email is changing, ensure the new address is not taken
        if (!customer.getEmail().equalsIgnoreCase(request.getEmail())
                && customerRepository.existsByEmail(request.getEmail())) {
            throw new BusinessRuleException(
                    "Email '" + request.getEmail() + "' is already in use by another customer");
        }

        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setEmail(request.getEmail());
        customer.setPhoneNumber(request.getPhoneNumber());

        return CustomerResponse.from(customerRepository.save(customer));
    }

    // -----------------------------------------------------------------------
    // Delete
    // -----------------------------------------------------------------------

    /**
     * Deletes a customer record.
     *
     * <p>Because {@code Customer} is on the "aggregated" side of the relationship,
     * deleting a customer does <em>not</em> cascade to their past orders.
     * The FK column on the order table is not nullable, so this operation will fail
     * at the DB level if the customer still has existing orders. In a production system,
     * you would first cancel/archive the orders or implement soft-delete.
     *
     * @param id the customer to delete
     */
    public void deleteCustomer(Long id) {
        Customer customer = findOrThrow(id);
        customerRepository.delete(customer);
        log.info("Customer deleted: id={}", id);
    }

    // -----------------------------------------------------------------------
    // Internal helper
    // -----------------------------------------------------------------------

    private Customer findOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }
}
