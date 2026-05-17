package com.restaurant;

import com.restaurant.entity.Beverage;
import com.restaurant.entity.Customer;
import com.restaurant.entity.MainCourse;
import com.restaurant.repository.CustomerRepository;
import com.restaurant.repository.MenuRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Seeds the in-memory H2 database with sample data on application startup.
 *
 * <p>This runner makes it trivial to test the API immediately after launch without
 * needing to POST entities manually. It creates sample customers and menu items of
 * both subtypes ({@link Beverage} and {@link MainCourse}), demonstrating that JPA
 * correctly persists and retrieves the entire inheritance hierarchy.
 *
 * <p>Remove or conditionally disable this class for production deployments.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final MenuRepository menuRepository;

    @Override
    public void run(String... args) {
        log.info("=== Seeding demo data ===");
        seedCustomers();
        seedMenuItems();
        log.info("=== Seeding complete. Customers: {}, Menu items: {} ===",
                customerRepository.count(), menuRepository.count());
    }

    private void seedCustomers() {
        customerRepository.save(new Customer("Alice", "Johnson", "alice@example.com", "+94771234567"));
        customerRepository.save(new Customer("Bob", "Smith",   "bob@example.com",   "+94779876543"));
        customerRepository.save(new Customer("Carol", "Lee",   "carol@example.com",  null));
    }

    private void seedMenuItems() {
        // ── Beverages (Inheritance subtype 1) ────────────────────────────────
        menuRepository.save(new Beverage(
                "Espresso", new BigDecimal("3.50"),
                "Strong Italian-style espresso, single shot", 60, true));

        menuRepository.save(new Beverage(
                "Fresh Orange Juice", new BigDecimal("4.20"),
                "Cold-pressed seasonal oranges", 300, false));

        menuRepository.save(new Beverage(
                "Iced Latte", new BigDecimal("5.00"),
                "Double espresso over ice with steamed milk", 350, true));

        // ── Main Courses (Inheritance subtype 2) ─────────────────────────────
        menuRepository.save(new MainCourse(
                "Spaghetti Carbonara", new BigDecimal("14.90"),
                "Classic Roman pasta with guanciale and pecorino",
                "Italian", 720, false));

        menuRepository.save(new MainCourse(
                "Grilled Salmon", new BigDecimal("18.50"),
                "Atlantic salmon with lemon-herb butter and seasonal vegetables",
                "Mediterranean", 540, false));

        menuRepository.save(new MainCourse(
                "Margherita Pizza", new BigDecimal("12.00"),
                "Thin-crust with San Marzano tomatoes and buffalo mozzarella",
                "Italian", 680, true));

        menuRepository.save(new MainCourse(
                "Pad Thai", new BigDecimal("13.50"),
                "Wok-fried rice noodles with tamarind, peanuts, and tofu",
                "Thai", 610, true));
    }
}
