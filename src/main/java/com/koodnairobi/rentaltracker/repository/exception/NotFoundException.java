package com.koodnairobi.rentaltracker.repository.exception;

/** A query expected exactly one row and found none. */
public class NotFoundException extends RepositoryException {
    public NotFoundException(String message) {
        super(message);
    }
}
