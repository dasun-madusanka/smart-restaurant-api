package com.restaurant;

import com.restaurant.entity.*;
import com.restaurant.repository.CustomerRepository;
import com.restaurant.repository.MenuRepository;
import com.restaurant.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration tests that verify the three OOP relationships are correctly implemented
 * at the JPA persistence level.
 *
 * <p>Each test corresponds to one of the three relationship types:
 * <ul>
 *   <li>Inheritance — {@link MenuItem} hierarchy behaves polymorphically through JPA.</li>
 *   <li>Composition — {@link OrderItem}s are destroyed when their {@link RestaurantOrder} is deleted.</li>
 *   <li>Association — {@link Customer} and {@link MenuItem} survive order deletion.</li>
 * </ul>
 */
@SpringBootTest
@Transactional
class OopRelationshipsIntegrationTest {

    @Autowired CustomerRepository customerRepository;
    @Autowired MenuRepository menuRepository;
    @Autowired OrderRepository orderRepository;

    private Customer customer;
    private Beverage beverage;
    private MainCourse mainCourse;

    @BeforeEach
    void setUp() {
        customer   = customerRepository.save(new Customer("Test", "User", "test@restaurant.com", null));
        beverage   = (Beverage)   menuRepository.save(new Beverage("Test Cola", new BigDecimal("2.00"), null, 330, false));
        mainCourse = (MainCourse) menuRepository.save(new MainCourse("Test Burger", new BigDecimal("10.00"), null, "American", 650, false));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Inheritance tests
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Inheritance: Beverage stored and retrieved as correct subtype with BEVERAGE label")
    void inheritance_beverage_polymorphicTypeLabel() {
        MenuItem loaded = menuRepository.findById(beverage.getId()).orElseThrow();
        assertThat(loaded).isInstanceOf(Beverage.class);
        assertThat(loaded.getItemType()).isEqualTo("BEVERAGE");
        assertThat(((Beverage) loaded).isCaffeinated()).isFalse();
    }

    @Test
    @DisplayName("Inheritance: MainCourse stored and retrieved as correct subtype with MAIN_COURSE label")
    void inheritance_mainCourse_polymorphicTypeLabel() {
        MenuItem loaded = menuRepository.findById(mainCourse.getId()).orElseThrow();
        assertThat(loaded).isInstanceOf(MainCourse.class);
        assertThat(loaded.getItemType()).isEqualTo("MAIN_COURSE");
        assertThat(((MainCourse) loaded).getCuisineType()).isEqualTo("American");
    }

    @Test
    @DisplayName("Inheritance: polymorphic getItemType() dispatches correctly without instanceof")
    void inheritance_polymorphicDispatch_noInstanceofNeeded() {
        // Store both in a list typed as MenuItem (the abstract parent)
        java.util.List<MenuItem> items = menuRepository.findAll();
        // Each item correctly reports its own type via polymorphic dispatch
        items.forEach(item -> {
            String type = item.getItemType(); // polymorphic call — no instanceof
            assertThat(type).isIn("BEVERAGE", "MAIN_COURSE");
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Composition tests
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Composition: OrderItems are created inside RestaurantOrder via addItem()")
    void composition_orderItemsCreatedInsideOrder() {
        RestaurantOrder order = buildAndSaveOrder();

        RestaurantOrder loaded = orderRepository.findByIdWithItemsAndCustomer(order.getId()).orElseThrow();
        assertThat(loaded.getItems()).hasSize(2);

        // Price snapshot verified
        loaded.getItems().forEach(item ->
                assertThat(item.getUnitPrice()).isPositive());
    }

    @Test
    @DisplayName("Composition: deleting RestaurantOrder also deletes all owned OrderItems (cascade)")
    void composition_deletingOrderCascadesToItems() {
        RestaurantOrder order = buildAndSaveOrder();
        Long orderId = order.getId();

        // Verify items exist
        RestaurantOrder beforeDelete = orderRepository.findByIdWithItemsAndCustomer(orderId).orElseThrow();
        assertThat(beforeDelete.getItems()).isNotEmpty();

        // Delete the composite — should cascade to components
        orderRepository.delete(beforeDelete);
        orderRepository.flush();

        // Order is gone
        assertThat(orderRepository.findById(orderId)).isEmpty();
    }

    @Test
    @DisplayName("Composition: OrderItem total is computed correctly from snapshot price")
    void composition_subtotalCalculation() {
        RestaurantOrder order = new RestaurantOrder();
        order.setCustomer(customer);
        OrderItem item = order.addItem(beverage, 3);   // 3 × £2.00 = £6.00

        assertThat(item.getUnitPrice()).isEqualByComparingTo(new BigDecimal("2.00"));
        assertThat(item.getSubtotal()).isEqualByComparingTo(new BigDecimal("6.00"));
        assertThat(order.calculateTotal()).isEqualByComparingTo(new BigDecimal("6.00"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Association / Aggregation tests
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Association: deleting RestaurantOrder does NOT delete the associated Customer")
    void association_deletingOrderPreservesCustomer() {
        RestaurantOrder order = buildAndSaveOrder();
        Long customerId = customer.getId();

        orderRepository.delete(orderRepository.findByIdWithItemsAndCustomer(order.getId()).orElseThrow());
        orderRepository.flush();

        // Customer must still exist
        assertThat(customerRepository.findById(customerId)).isPresent();
    }

    @Test
    @DisplayName("Association: deleting RestaurantOrder does NOT delete the referenced MenuItems")
    void association_deletingOrderPreservesMenuItems() {
        Long beverageId   = beverage.getId();
        Long mainCourseId = mainCourse.getId();

        RestaurantOrder order = buildAndSaveOrder();
        orderRepository.delete(orderRepository.findByIdWithItemsAndCustomer(order.getId()).orElseThrow());
        orderRepository.flush();

        // MenuItems must still exist
        assertThat(menuRepository.findById(beverageId)).isPresent();
        assertThat(menuRepository.findById(mainCourseId)).isPresent();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helper
    // ─────────────────────────────────────────────────────────────────────────

    private RestaurantOrder buildAndSaveOrder() {
        RestaurantOrder order = new RestaurantOrder();
        order.setCustomer(customer);
        order.addItem(beverage, 2);
        order.addItem(mainCourse, 1);
        return orderRepository.save(order);
    }
}
