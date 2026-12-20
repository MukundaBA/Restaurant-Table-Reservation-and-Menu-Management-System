package com.bmsce.restaurantreservation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bmsce.restaurantreservation.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Integer> {

    Optional<Customer> findFirstByEmailIgnoreCaseOrderByCustomerIdAsc(String email);
}
