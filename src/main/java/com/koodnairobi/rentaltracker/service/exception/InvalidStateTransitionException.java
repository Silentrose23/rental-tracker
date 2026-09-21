package com.koodnairobi.rentaltracker.service.exception;

/** Raised when the app tries to move an item to a status its state machine does not allow. */
public class InvalidStateTransitionException extends RuntimeException {
    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
