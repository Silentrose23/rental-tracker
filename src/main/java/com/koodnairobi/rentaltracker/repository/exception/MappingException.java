package com.koodnairobi.rentaltracker.repository.exception;

/** A row came back from the database but would not map into its domain object. */
public class MappingException extends RepositoryException {
    public MappingException(String message, Throwable cause) {
        super(message, cause);
    }
}
