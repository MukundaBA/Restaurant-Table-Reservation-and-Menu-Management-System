package com.bmsce.restaurantreservation.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.bmsce.restaurantreservation.entity.DiningTable;

public interface DiningTableRepository extends JpaRepository<DiningTable, Integer> {

    Optional<DiningTable> findByTableNumber(Integer tableNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DiningTable> findForUpdateByTableId(Integer tableId);
}
