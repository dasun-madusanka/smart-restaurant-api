package com.restaurant.controller;

import com.restaurant.dto.MenuItemDto.MenuItemRequest;
import com.restaurant.dto.MenuItemDto.MenuItemResponse;
import com.restaurant.service.MenuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for {@link com.restaurant.entity.MenuItem} resources.
 *
 * <p>Handles all menu management operations polymorphically — the same endpoints
 * serve both {@link com.restaurant.entity.Beverage} and
 * {@link com.restaurant.entity.MainCourse} items. The concrete type is communicated
 * via the {@code itemType} field in requests and responses.
 *
 * <p>Base path: {@code /api/menu}
 */
@RestController
@RequestMapping("/api/menu")
@RequiredArgsConstructor
@Slf4j
public class MenuController {

    private final MenuService menuService;

    /**
     * {@code POST /api/menu} — Create a new menu item (Beverage or MainCourse).
     *
     * <p>Example request body for a Beverage:
     * <pre>{@code
     * {
     *   "itemType": "BEVERAGE",
     *   "name": "Espresso",
     *   "price": 3.50,
     *   "description": "Strong Italian espresso",
     *   "volumeMl": 60,
     *   "caffeinated": true
     * }
     * }</pre>
     *
     * <p>Example request body for a MainCourse:
     * <pre>{@code
     * {
     *   "itemType": "MAIN_COURSE",
     *   "name": "Spaghetti Carbonara",
     *   "price": 14.90,
     *   "description": "Classic Roman pasta",
     *   "cuisineType": "Italian",
     *   "calories": 720,
     *   "vegetarian": false
     * }
     * }</pre>
     */
    @PostMapping
    public ResponseEntity<MenuItemResponse> createMenuItem(
            @Valid @RequestBody MenuItemRequest request) {
        log.debug("POST /api/menu — creating item of type '{}'", request.getItemType());
        MenuItemResponse response = menuService.createMenuItem(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * {@code GET /api/menu} — List all menu items (all subtypes).
     * Use {@code ?available=true} to filter to currently available items only.
     */
    @GetMapping
    public ResponseEntity<List<MenuItemResponse>> getMenuItems(
            @RequestParam(required = false) Boolean available) {
        List<MenuItemResponse> items = Boolean.TRUE.equals(available)
                ? menuService.getAvailableMenuItems()
                : menuService.getAllMenuItems();
        return ResponseEntity.ok(items);
    }

    /**
     * {@code GET /api/menu/{id}} — Retrieve a single menu item by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<MenuItemResponse> getMenuItemById(@PathVariable Long id) {
        return ResponseEntity.ok(menuService.getMenuItemById(id));
    }

    /**
     * {@code PUT /api/menu/{id}} — Update a menu item's details.
     */
    @PutMapping("/{id}")
    public ResponseEntity<MenuItemResponse> updateMenuItem(
            @PathVariable Long id,
            @Valid @RequestBody MenuItemRequest request) {
        return ResponseEntity.ok(menuService.updateMenuItem(id, request));
    }

    /**
     * {@code PATCH /api/menu/{id}/availability} — Toggle availability.
     *
     * <p>Request body: {@code {"available": false}}
     */
    @PatchMapping("/{id}/availability")
    public ResponseEntity<MenuItemResponse> setAvailability(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body) {
        Boolean available = body.get("available");
        if (available == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(menuService.setAvailability(id, available));
    }

    /**
     * {@code DELETE /api/menu/{id}} — Permanently delete a menu item.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMenuItem(@PathVariable Long id) {
        menuService.deleteMenuItem(id);
        return ResponseEntity.noContent().build();
    }
}
