package org.itat.pizzeria.service;

public class OrderRequestException extends RuntimeException {

    public OrderRequestException(String message) {
        super(message);
    }
}
