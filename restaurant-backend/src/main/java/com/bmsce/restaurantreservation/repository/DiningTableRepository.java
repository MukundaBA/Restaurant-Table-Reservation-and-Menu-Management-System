package com.bmsce.restaurantreservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bmsce.restaurantreservation.entity.DiningTable;

public interface DiningTableRepository extends JpaRepository<DiningTable, Integer> {
}
