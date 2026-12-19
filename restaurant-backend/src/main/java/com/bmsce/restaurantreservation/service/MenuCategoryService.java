package com.bmsce.restaurantreservation.service;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.bmsce.restaurantreservation.entity.MenuCategory;
import com.bmsce.restaurantreservation.repository.MenuCategoryRepository;
import com.bmsce.restaurantreservation.repository.MenuItemRepository;

@Service
@Transactional(readOnly = true)
public class MenuCategoryService {

    private final MenuCategoryRepository categoryRepository;
    private final MenuItemRepository itemRepository;

    public MenuCategoryService(MenuCategoryRepository categoryRepository, MenuItemRepository itemRepository) {
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
    }

    // The existing schema has no unique index on category_name.
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public MenuCategory createMenuCategory(MenuCategory category) {
        Assert.notNull(category, "Category is required");
        Assert.isNull(category.getCategoryId(), "New categories must not have an ID");
        validate(category, null);
        category.setCategoryName(category.getCategoryName().strip());
        return categoryRepository.save(category);
    }

    public List<MenuCategory> getAllMenuCategories() {
        return categoryRepository.findAll();
    }

    public MenuCategory getMenuCategoryById(Integer categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NoSuchElementException("Category not found with ID: " + categoryId));
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public MenuCategory updateMenuCategory(Integer categoryId, MenuCategory category) {
        MenuCategory existing = getMenuCategoryById(categoryId);
        Assert.notNull(category, "Category is required");
        validate(category, categoryId);
        existing.setCategoryName(category.getCategoryName().strip());
        existing.setDescription(category.getDescription());
        existing.setActive(category.getActive());
        return categoryRepository.save(existing);
    }

    @Transactional
    public void deleteMenuCategory(Integer categoryId) {
        MenuCategory category = getMenuCategoryById(categoryId);
        Assert.state(!itemRepository.existsByCategory(category), "Category is referenced by menu items");
        categoryRepository.delete(category);
    }

    private void validate(MenuCategory category, Integer categoryId) {
        Assert.hasText(category.getCategoryName(), "Category name is required");
        Assert.notNull(category.getActive(), "Category active flag is required");
        String name = category.getCategoryName().strip();
        Assert.isTrue(name.length() <= 100, "Category name exceeds 100 characters");
        boolean duplicate = categoryRepository.findByCategoryNameIgnoreCase(name)
                .filter(match -> !match.getCategoryId().equals(categoryId))
                .isPresent();
        Assert.state(!duplicate, "Category name already exists: " + name);
    }
}
