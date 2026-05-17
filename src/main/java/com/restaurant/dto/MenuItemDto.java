package com.restaurant.dto;

import com.restaurant.entity.Beverage;
import com.restaurant.entity.MainCourse;
import com.restaurant.entity.MenuItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * DTOs for creating and viewing {@link MenuItem} instances polymorphically.
 */
public final class MenuItemDto {

    private MenuItemDto() { /* utility class */ }

    // -----------------------------------------------------------------------
    // Inbound DTO
    // -----------------------------------------------------------------------

    /**
     * Payload accepted by {@code POST /api/menu}.
     *
     * <p>A single request DTO covers both subtypes. The {@code itemType} field
     * drives which concrete subclass the service layer instantiates, demonstrating
     * the <em>Factory</em> usage of polymorphism on the way in (contrast with the
     * polymorphic {@code getItemType()} dispatch on the way out).
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MenuItemRequest {

        /**
         * Discriminator: must be {@code "BEVERAGE"} or {@code "MAIN_COURSE"}.
         * The service layer uses this to decide which subclass to construct.
         */
        @NotBlank(message = "itemType is required (BEVERAGE or MAIN_COURSE)")
        private String itemType;

        @NotBlank(message = "name is required")
        private String name;

        @NotNull(message = "price is required")
        @Positive(message = "price must be greater than zero")
        private BigDecimal price;

        private String description;

        // --- Beverage-specific (optional for MainCourse) ---
        private Integer volumeMl;
        private Boolean caffeinated;

        // --- MainCourse-specific (optional for Beverage) ---
        private String cuisineType;
        private Integer calories;
        private Boolean vegetarian;
    }

    // -----------------------------------------------------------------------
    // Outbound DTO
    // -----------------------------------------------------------------------

    /**
     * Flat read-only view of any {@link MenuItem} subtype.
     *
     * <p>The {@code itemType} field is populated by the polymorphic call
     * {@link MenuItem#getItemType()}, so clients always know which category
     * they are looking at without needing to inspect the concrete class.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    public static class MenuItemResponse {

        private Long id;
        /** Stable string label: {@code "BEVERAGE"} or {@code "MAIN_COURSE"}. */
        private String itemType;
        private String name;
        private BigDecimal price;
        private String description;
        private boolean available;

        // Beverage-specific (null for MainCourse)
        private Integer volumeMl;
        private Boolean caffeinated;

        // MainCourse-specific (null for Beverage)
        private String cuisineType;
        private Integer calories;
        private Boolean vegetarian;

        /**
         * Converts any {@link MenuItem} subtype to this response DTO using polymorphism.
         *
         * <p>The {@code instanceof} pattern-match here is the correct boundary between
         * the generic DTO layer and the typed entity layer. The service and controller
         * layers above this method never need to branch on type — they just call
         * {@code MenuItemResponse.from(item)} and receive a fully populated DTO.
         *
         * @param item any concrete {@code MenuItem}; must not be {@code null}
         * @return a populated response DTO
         */
        public static MenuItemResponse from(MenuItem item) {
            MenuItemResponse dto = new MenuItemResponse();
            dto.id = item.getId();
            dto.itemType = item.getItemType();   // polymorphic dispatch
            dto.name = item.getName();
            dto.price = item.getPrice();
            dto.description = item.getDescription();
            dto.available = item.isAvailable();

            if (item instanceof Beverage beverage) {
                dto.volumeMl = beverage.getVolumeMl();
                dto.caffeinated = beverage.isCaffeinated();
            } else if (item instanceof MainCourse mainCourse) {
                dto.cuisineType = mainCourse.getCuisineType();
                dto.calories = mainCourse.getCalories();
                dto.vegetarian = mainCourse.isVegetarian();
            }

            return dto;
        }
    }
}
