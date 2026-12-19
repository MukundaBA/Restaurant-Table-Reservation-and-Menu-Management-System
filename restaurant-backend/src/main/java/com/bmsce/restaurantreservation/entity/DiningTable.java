package com.bmsce.restaurantreservation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "dining_tables")
public class DiningTable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "table_id")
    private Integer tableId;

    @NotNull(message = "Table number is required")
    @Column(name = "table_number", nullable = false, unique = true)
    private Integer tableNumber;

    @NotNull(message = "Seating capacity is required")
    @Positive(message = "Seating capacity must be positive")
    @Column(name = "seating_capacity", nullable = false)
    private Integer seatingCapacity;

    @NotBlank(message = "Section name is required")
    @Size(max = 100, message = "Section name cannot exceed 100 characters")
    @Column(name = "section_name", nullable = false, length = 100)
    private String sectionName;

    @NotNull(message = "Table status is required")
    @Pattern(regexp = "(?i)AVAILABLE|MAINTENANCE", message = "Table status must be AVAILABLE or MAINTENANCE")
    @Column(name = "table_status", nullable = false, length = 30)
    private String tableStatus;

    public DiningTable() {
    }

    public DiningTable(Integer tableNumber, Integer seatingCapacity,
                       String sectionName, String tableStatus) {
        this.tableNumber = tableNumber;
        this.seatingCapacity = seatingCapacity;
        this.sectionName = sectionName;
        this.tableStatus = tableStatus;
    }

    public Integer getTableId() {
        return tableId;
    }

    public void setTableId(Integer tableId) {
        this.tableId = tableId;
    }

    public Integer getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(Integer tableNumber) {
        this.tableNumber = tableNumber;
    }

    public Integer getSeatingCapacity() {
        return seatingCapacity;
    }

    public void setSeatingCapacity(Integer seatingCapacity) {
        this.seatingCapacity = seatingCapacity;
    }

    public String getSectionName() {
        return sectionName;
    }

    public void setSectionName(String sectionName) {
        this.sectionName = sectionName;
    }

    public String getTableStatus() {
        return tableStatus;
    }

    public void setTableStatus(String tableStatus) {
        this.tableStatus = tableStatus;
    }
}
