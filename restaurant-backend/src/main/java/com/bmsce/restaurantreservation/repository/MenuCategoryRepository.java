package com.bmsce.restaurantreservation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bmsce.restaurantreservation.entity.MenuCategory;

public interface MenuCategoryRepository extends JpaRepository<MenuCategory, Integer> {

    Optional<MenuCategory> findByCategoryNameIgnoreCase(String categoryName);
}
