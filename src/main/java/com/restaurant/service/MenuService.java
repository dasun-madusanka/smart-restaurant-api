package com.restaurant.service;

import com.restaurant.dto.MenuItemDto.MenuItemRequest;
import com.restaurant.dto.MenuItemDto.MenuItemResponse;
import com.restaurant.entity.Beverage;
import com.restaurant.entity.MainCourse;
import com.restaurant.entity.MenuItem;
import com.restaurant.exception.BusinessRuleException;
import com.restaurant.exception.ResourceNotFoundException;
import com.restaurant.repository.MenuRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service layer for {@link MenuItem} lifecycle management.
 *
 * <p>This service is the primary demonstration of the <b>Inheritance / Polymorphism</b>
 * OOP principle at the service layer:
 * <ul>
 *   <li>{@link #createMenuItem} acts as a <em>factory</em> — it decides which concrete
 *       subclass ({@link Beverage} or {@link MainCourse}) to instantiate based on the
 *       {@code itemType} field in the request. Once created, the item is handled
 *       uniformly as a {@link MenuItem} reference.</li>
 *   <li>Read operations return {@link MenuItem} references whose concrete type is
 *       preserved by JPA (JOINED inheritance). Callers do not need to know the
 *       concrete type — {@link MenuItemResponse#from(MenuItem)} uses the polymorphic
 *       {@code getItemType()} call to populate the DTO correctly.</li>
 * </ul>
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MenuService {

    private final MenuRepository menuRepository;

    // -----------------------------------------------------------------------
    // Create — polymorphic factory
    // -----------------------------------------------------------------------

    /**
     * Creates a new menu item of the type specified by {@code request.getItemType()}.
     *
     * <p>This method is the service-layer equivalent of the <em>Factory Method</em> pattern.
     * It reads the {@code itemType} discriminator and instantiates the correct concrete
     * subclass. After creation the item is treated uniformly as a {@code MenuItem}.
     *
     * @param request the creation payload
     * @return the persisted item as a response DTO
     * @throws BusinessRuleException if {@code itemType} is not a recognised value
     */
    public MenuItemResponse createMenuItem(MenuItemRequest request) {
        log.debug("Creating menu item of type: {}", request.getItemType());

        MenuItem item = buildMenuItem(request);
        MenuItem saved = menuRepository.save(item);

        log.info("Menu item created: id={}, type={}, name='{}'",
                saved.getId(), saved.getItemType(), saved.getName());
        return MenuItemResponse.from(saved);
    }

    /**
     * Instantiates the correct {@link MenuItem} subclass based on {@code itemType}.
     *
     * <p>This is the only place in the codebase where the concrete type is chosen.
     * Everywhere else, the code works against the abstract {@code MenuItem} type,
     * which is the essence of the Open/Closed Principle built on top of Inheritance.
     */
    private MenuItem buildMenuItem(MenuItemRequest r) {
        return switch (r.getItemType().toUpperCase()) {
            case "BEVERAGE" -> new Beverage(
                    r.getName(),
                    r.getPrice(),
                    r.getDescription(),
                    r.getVolumeMl(),
                    Boolean.TRUE.equals(r.getCaffeinated())
            );
            case "MAIN_COURSE" -> new MainCourse(
                    r.getName(),
                    r.getPrice(),
                    r.getDescription(),
                    r.getCuisineType(),
                    r.getCalories(),
                    Boolean.TRUE.equals(r.getVegetarian())
            );
            default -> throw new BusinessRuleException(
                    "Unknown item type: '" + r.getItemType() + "'. Must be BEVERAGE or MAIN_COURSE");
        };
    }

    // -----------------------------------------------------------------------
    // Read
    // -----------------------------------------------------------------------

    /**
     * Returns all menu items (all subtypes), wrapped in response DTOs.
     */
    @Transactional(readOnly = true)
    public List<MenuItemResponse> getAllMenuItems() {
        return menuRepository.findAll().stream()
                .map(MenuItemResponse::from)
                .toList();
    }

    /**
     * Returns only items currently available for ordering.
     */
    @Transactional(readOnly = true)
    public List<MenuItemResponse> getAvailableMenuItems() {
        return menuRepository.findByAvailableTrue().stream()
                .map(MenuItemResponse::from)
                .toList();
    }

    /**
     * Retrieves a single menu item by its ID.
     *
     * @param id the menu item's primary key
     * @return the item as a response DTO
     * @throws ResourceNotFoundException if no item exists with that ID
     */
    @Transactional(readOnly = true)
    public MenuItemResponse getMenuItemById(Long id) {
        MenuItem item = findOrThrow(id);
        return MenuItemResponse.from(item);
    }

    // -----------------------------------------------------------------------
    // Update
    // -----------------------------------------------------------------------

    /**
     * Updates the common fields of an existing menu item.
     *
     * <p>Subtype-specific fields (e.g., {@code volumeMl} for a Beverage) are updated
     * by pattern-matching on the concrete type. This is safe here because this is the
     * layer responsible for managing the entity lifecycle.
     *
     * @param id      the ID of the menu item to update
     * @param request the new field values
     * @return the updated item as a response DTO
     */
    public MenuItemResponse updateMenuItem(Long id, MenuItemRequest request) {
        MenuItem item = findOrThrow(id);

        // Update common base fields
        item.setName(request.getName());
        item.setPrice(request.getPrice());
        item.setDescription(request.getDescription());

        // Update subtype-specific fields via safe pattern matching
        if (item instanceof Beverage beverage) {
            if (request.getVolumeMl() != null) beverage.setVolumeMl(request.getVolumeMl());
            if (request.getCaffeinated() != null) beverage.setCaffeinated(request.getCaffeinated());
        } else if (item instanceof MainCourse mainCourse) {
            if (request.getCuisineType() != null) mainCourse.setCuisineType(request.getCuisineType());
            if (request.getCalories() != null) mainCourse.setCalories(request.getCalories());
            if (request.getVegetarian() != null) mainCourse.setVegetarian(request.getVegetarian());
        }

        return MenuItemResponse.from(menuRepository.save(item));
    }

    /**
     * Toggles the {@code available} flag on a menu item.
     * Used to temporarily hide items (e.g., sold-out dishes) without deleting them.
     *
     * @param id        the menu item's primary key
     * @param available the desired state
     * @return the updated item response
     */
    public MenuItemResponse setAvailability(Long id, boolean available) {
        MenuItem item = findOrThrow(id);
        item.setAvailable(available);
        return MenuItemResponse.from(menuRepository.save(item));
    }

    // -----------------------------------------------------------------------
    // Delete
    // -----------------------------------------------------------------------

    /**
     * Permanently removes a menu item.
     *
     * <p>In a production system you would likely soft-delete (set {@code available=false})
     * rather than hard-delete, to preserve historical order data integrity.
     *
     * @param id the menu item to delete
     */
    public void deleteMenuItem(Long id) {
        MenuItem item = findOrThrow(id);
        menuRepository.delete(item);
        log.info("Menu item deleted: id={}", id);
    }

    // -----------------------------------------------------------------------
    // Package-accessible query used by OrderService
    // -----------------------------------------------------------------------

    /**
     * Finds a {@link MenuItem} by ID, throwing if missing or unavailable.
     *
     * <p>This method is also called by {@link OrderService} when resolving item IDs
     * from an order request, enforcing that only available items can be ordered.
     *
     * @param id the item's primary key
     * @return the managed JPA entity
     * @throws ResourceNotFoundException if the item does not exist
     * @throws BusinessRuleException     if the item exists but is marked unavailable
     */
    MenuItem findAvailableOrThrow(Long id) {
        MenuItem item = findOrThrow(id);
        if (!item.isAvailable()) {
            throw new BusinessRuleException(
                    "Menu item '" + item.getName() + "' (id=" + id + ") is currently unavailable");
        }
        return item;
    }

    // -----------------------------------------------------------------------
    // Internal helper
    // -----------------------------------------------------------------------

    private MenuItem findOrThrow(Long id) {
        return menuRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MenuItem", id));
    }
}
