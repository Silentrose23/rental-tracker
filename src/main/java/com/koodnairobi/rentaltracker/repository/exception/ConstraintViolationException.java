package com.koodnairobi.rentaltracker.repository.exception;

/** A write broke a NOT NULL, UNIQUE, CHECK, or foreign key rule. */
public class ConstraintViolationException extends RepositoryException {
    public ConstraintViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
