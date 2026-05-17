package com.restaurant.dto;

import com.restaurant.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request DTO used to advance a {@link com.restaurant.entity.RestaurantOrder}
 * through its lifecycle states via {@code PATCH /api/orders/{id}/status}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateOrderStatusRequest {

    @NotNull(message = "status is required")
    private OrderStatus status;
}
