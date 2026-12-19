package com.bmsce.restaurantreservation.exception;

public class ResourceConflictException extends IllegalStateException {

    public ResourceConflictException(String message) {
        super(message);
    }
}
