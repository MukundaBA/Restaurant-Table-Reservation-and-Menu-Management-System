package com.bmsce.restaurantreservation.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.bmsce.restaurantreservation.entity.MenuCategory;
import com.bmsce.restaurantreservation.service.MenuCategoryService;

@CrossOrigin(origins = "http://localhost:4200")
@RestController
@RequestMapping("/api/menu-categories")
public class MenuCategoryController {

    private final MenuCategoryService menuCategoryService;

    public MenuCategoryController(MenuCategoryService menuCategoryService) {
        this.menuCategoryService = menuCategoryService;
    }

    @PostMapping
    public ResponseEntity<MenuCategory> createMenuCategory(@RequestBody MenuCategory menuCategory) {
        return ResponseEntity.status(HttpStatus.CREATED).body(menuCategoryService.createMenuCategory(menuCategory));
    }

    @GetMapping
    public ResponseEntity<List<MenuCategory>> getAllMenuCategories() {
        return ResponseEntity.ok(menuCategoryService.getAllMenuCategories());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MenuCategory> getMenuCategoryById(@PathVariable Integer id) {
        return ResponseEntity.ok(menuCategoryService.getMenuCategoryById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MenuCategory> updateMenuCategory(
            @PathVariable Integer id, @RequestBody MenuCategory menuCategory) {
        if (menuCategory.getCategoryId() != null && !id.equals(menuCategory.getCategoryId())) {
            throw new IllegalArgumentException("The request body ID must match the URL ID");
        }
        return ResponseEntity.ok(menuCategoryService.updateMenuCategory(id, menuCategory));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMenuCategory(@PathVariable Integer id) {
        menuCategoryService.deleteMenuCategory(id);
        return ResponseEntity.noContent().build();
    }
}
