package com.koodnairobi.rentaltracker.repository.exception;

/** The database file could not be opened: missing, wrong path, or bad permissions. */
public class DatabaseConnectionException extends RepositoryException {
    public DatabaseConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
