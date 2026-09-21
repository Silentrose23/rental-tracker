package com.koodnairobi.rentaltracker.service.exception;

/** Raised when an item that is rented or unlisted is picked for a new rental. */
public class ItemUnavailableException extends RuntimeException {
    public ItemUnavailableException(String message) {
        super(message);
    }
}
