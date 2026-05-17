package com.restaurant.dto;

import com.restaurant.entity.Customer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTOs for creating and viewing {@link Customer} records.
 *
 * <p>Keeping request and response as top-level nested classes within a single file
 * makes the contract for each resource easy to locate.
 */
public final class CustomerDto {

    private CustomerDto() { /* utility class — do not instantiate */ }

    // -----------------------------------------------------------------------
    // Inbound DTO
    // -----------------------------------------------------------------------

    /**
     * Payload accepted by {@code POST /api/customers}.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerRequest {

        @NotBlank(message = "First name is required")
        private String firstName;

        @NotBlank(message = "Last name is required")
        private String lastName;

        @Email(message = "Must be a valid email address")
        @NotBlank(message = "Email is required")
        private String email;

        private String phoneNumber;
    }

    // -----------------------------------------------------------------------
    // Outbound DTO
    // -----------------------------------------------------------------------

    /**
     * Read-only view of a customer returned by the API.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    public static class CustomerResponse {

        private Long id;
        private String firstName;
        private String lastName;
        private String fullName;
        private String email;
        private String phoneNumber;

        /**
         * Static factory that converts a {@link Customer} entity to this DTO.
         *
         * @param customer the entity to represent
         * @return a populated {@code CustomerResponse}
         */
        public static CustomerResponse from(Customer customer) {
            CustomerResponse dto = new CustomerResponse();
            dto.id = customer.getId();
            dto.firstName = customer.getFirstName();
            dto.lastName = customer.getLastName();
            dto.fullName = customer.getFullName();
            dto.email = customer.getEmail();
            dto.phoneNumber = customer.getPhoneNumber();
            return dto;
        }
    }
}
