package com.bmsce.restaurantreservation.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.service.DiningTableService;

@CrossOrigin(origins = "http://localhost:4200")
@RestController
@RequestMapping("/api/dining-tables")
public class DiningTableController {

    private final DiningTableService diningTableService;

    public DiningTableController(DiningTableService diningTableService) {
        this.diningTableService = diningTableService;
    }

    @PostMapping
    public ResponseEntity<DiningTable> createDiningTable(@RequestBody DiningTable diningTable) {
        return ResponseEntity.status(HttpStatus.CREATED).body(diningTableService.createDiningTable(diningTable));
    }

    @GetMapping
    public ResponseEntity<List<DiningTable>> getAllDiningTables() {
        return ResponseEntity.ok(diningTableService.getAllDiningTables());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DiningTable> getDiningTableById(@PathVariable Integer id) {
        return ResponseEntity.ok(diningTableService.getDiningTableById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DiningTable> updateDiningTable(
            @PathVariable Integer id, @RequestBody DiningTable diningTable) {
        if (diningTable.getTableId() != null && !id.equals(diningTable.getTableId())) {
            throw new IllegalArgumentException("The request body ID must match the URL ID");
        }
        return ResponseEntity.ok(diningTableService.updateDiningTable(id, diningTable));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDiningTable(@PathVariable Integer id) {
        diningTableService.deleteDiningTable(id);
        return ResponseEntity.noContent().build();
    }
}
