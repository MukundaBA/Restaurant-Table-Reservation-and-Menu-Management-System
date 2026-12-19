package com.bmsce.restaurantreservation.exception;

import java.util.NoSuchElementException;

public class ResourceNotFoundException extends NoSuchElementException {

    public ResourceNotFoundException(String resource, Integer id) {
        super(resource + " not found with ID: " + id);
    }
}
