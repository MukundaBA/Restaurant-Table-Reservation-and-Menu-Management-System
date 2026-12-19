package com.bmsce.restaurantreservation.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.bmsce.restaurantreservation.entity.MenuCategory;
import com.bmsce.restaurantreservation.entity.MenuItem;
import com.bmsce.restaurantreservation.exception.InvalidRequestException;
import com.bmsce.restaurantreservation.exception.ResourceNotFoundException;
import com.bmsce.restaurantreservation.repository.MenuCategoryRepository;
import com.bmsce.restaurantreservation.repository.MenuItemRepository;

@Service
@Transactional(readOnly = true)
public class MenuItemService {

    private final MenuItemRepository itemRepository;
    private final MenuCategoryRepository categoryRepository;

    public MenuItemService(MenuItemRepository itemRepository, MenuCategoryRepository categoryRepository) {
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public MenuItem createMenuItem(MenuItem item) {
        Assert.notNull(item, "Menu item is required");
        if (item.getItemId() != null) {
            throw new InvalidRequestException("itemId", "New menu items must not have an ID");
        }
        item.setCategory(validateAndFindCategory(item));
        return itemRepository.save(item);
    }

    public List<MenuItem> getAllMenuItems() {
        return itemRepository.findAll();
    }

    public MenuItem getMenuItemById(Integer itemId) {
        return itemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item", itemId));
    }

    @Transactional
    public MenuItem updateMenuItem(Integer itemId, MenuItem item) {
        MenuItem existing = getMenuItemById(itemId);
        Assert.notNull(item, "Menu item is required");
        MenuCategory category = validateAndFindCategory(item);
        existing.setItemName(item.getItemName());
        existing.setDescription(item.getDescription());
        existing.setCategory(category);
        existing.setPrice(item.getPrice());
        existing.setDietaryLabel(item.getDietaryLabel());
        existing.setAvailabilityStatus(item.getAvailabilityStatus());
        return itemRepository.save(existing);
    }

    @Transactional
    public void deleteMenuItem(Integer itemId) {
        itemRepository.delete(getMenuItemById(itemId));
    }

    private MenuCategory validateAndFindCategory(MenuItem item) {
        Assert.hasText(item.getItemName(), "Item name is required");
        Assert.isTrue(item.getItemName().length() <= 150, "Item name exceeds 150 characters");
        Assert.hasText(item.getAvailabilityStatus(), "Availability status is required");
        Assert.isTrue(item.getAvailabilityStatus().length() <= 30, "Availability status exceeds 30 characters");
        BigDecimal price = item.getPrice();
        Assert.isTrue(price != null && price.signum() > 0, "Price must be positive");
        if (price.stripTrailingZeros().scale() > 2 || price.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new InvalidRequestException("price",
                    "Price cannot exceed 99999999.99 or have more than two decimal places");
        }
        Assert.notNull(item.getCategory(), "Category is required");
        Integer categoryId = item.getCategory().getCategoryId();
        if (categoryId == null) {
            throw new InvalidRequestException("category.categoryId", "Category ID is required");
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", categoryId));
    }
}
