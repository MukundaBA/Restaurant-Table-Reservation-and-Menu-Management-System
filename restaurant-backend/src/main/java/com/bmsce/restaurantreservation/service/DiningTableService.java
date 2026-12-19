package com.bmsce.restaurantreservation.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.exception.InvalidRequestException;
import com.bmsce.restaurantreservation.exception.ResourceConflictException;
import com.bmsce.restaurantreservation.exception.ResourceNotFoundException;
import com.bmsce.restaurantreservation.repository.DiningTableRepository;
import com.bmsce.restaurantreservation.repository.ReservationRepository;

@Service
@Transactional(readOnly = true)
public class DiningTableService {

    private final DiningTableRepository tableRepository;
    private final ReservationRepository reservationRepository;

    public DiningTableService(DiningTableRepository tableRepository, ReservationRepository reservationRepository) {
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public DiningTable createDiningTable(DiningTable table) {
        Assert.notNull(table, "Dining table is required");
        if (table.getTableId() != null) {
            throw new InvalidRequestException("tableId", "New tables must not have an ID");
        }
        validate(table, null);
        return tableRepository.save(table);
    }

    public List<DiningTable> getAllDiningTables() {
        return tableRepository.findAll();
    }

    public DiningTable getDiningTableById(Integer tableId) {
        return tableRepository.findById(tableId)
                .orElseThrow(() -> new ResourceNotFoundException("Dining table", tableId));
    }

    @Transactional
    public DiningTable updateDiningTable(Integer tableId, DiningTable table) {
        DiningTable existing = getDiningTableById(tableId);
        Assert.notNull(table, "Dining table is required");
        validate(table, tableId);
        existing.setTableNumber(table.getTableNumber());
        existing.setSeatingCapacity(table.getSeatingCapacity());
        existing.setSectionName(table.getSectionName());
        existing.setTableStatus(table.getTableStatus());
        return tableRepository.save(existing);
    }

    @Transactional
    public void deleteDiningTable(Integer tableId) {
        DiningTable table = getDiningTableById(tableId);
        if (reservationRepository.existsByDiningTable(table)) {
            throw new ResourceConflictException("Dining table is referenced by reservations");
        }
        tableRepository.delete(table);
    }

    private void validate(DiningTable table, Integer tableId) {
        Integer number = table.getTableNumber();
        Assert.notNull(number, "Table number is required");
        Assert.isTrue(table.getSeatingCapacity() != null && table.getSeatingCapacity() > 0,
                "Seating capacity must be positive");
        Assert.hasText(table.getSectionName(), "Section name is required");
        Assert.isTrue(table.getSectionName().length() <= 100, "Section name exceeds 100 characters");
        Assert.hasText(table.getTableStatus(), "Table status is required");
        Assert.isTrue(table.getTableStatus().length() <= 30, "Table status exceeds 30 characters");
        boolean duplicate = tableRepository.findByTableNumber(number)
                .filter(match -> !match.getTableId().equals(tableId))
                .isPresent();
        if (duplicate) {
            throw new ResourceConflictException("Table number already exists: " + number);
        }
    }
}
