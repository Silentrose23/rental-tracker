package com.koodnairobi.rentaltracker.repository.exception;

/**
 * Base type for every failure that can come out of the repository layer.
 * Callers above the repository catch the specific subtype they care about
 * rather than a bare {@link java.sql.SQLException}, so no other layer needs
 * to know JDBC exists.
 */
public abstract class RepositoryException extends RuntimeException {

    protected RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }

    protected RepositoryException(String message) {
        super(message);
    }
}
