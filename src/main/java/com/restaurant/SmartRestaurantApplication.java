package com.restaurant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Smart Restaurant Management System.
 *
 * <p>This application demonstrates three core OOP relationships:
 * <ul>
 *   <li><b>Inheritance:</b> {@code Beverage} and {@code MainCourse} extend abstract {@code MenuItem}.</li>
 *   <li><b>Composition:</b> {@code RestaurantOrder} owns {@code OrderItem} instances;
 *       items are destroyed when the order is deleted (CascadeType.ALL + orphanRemoval).</li>
 *   <li><b>Association/Aggregation:</b> {@code RestaurantOrder} references {@code Customer}
 *       and {@code OrderItem} references {@code MenuItem} — both survive independently
 *       when an order is deleted.</li>
 * </ul>
 */
@SpringBootApplication
public class SmartRestaurantApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartRestaurantApplication.class, args);
    }
}
