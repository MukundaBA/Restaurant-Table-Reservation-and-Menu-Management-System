package com.bmsce.restaurantreservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bmsce.restaurantreservation.entity.MenuCategory;
import com.bmsce.restaurantreservation.entity.MenuItem;

public interface MenuItemRepository extends JpaRepository<MenuItem, Integer> {

    boolean existsByCategory(MenuCategory category);

    boolean existsByCategoryAndItemNameIgnoreCase(MenuCategory category, String itemName);
}
