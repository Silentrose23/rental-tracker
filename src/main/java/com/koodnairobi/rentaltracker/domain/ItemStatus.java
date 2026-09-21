package com.koodnairobi.rentaltracker.domain;

/**
 * The three states a listed item can be in. The database CHECK constraint
 * mirrors this set, but the allowed moves between states are enforced in
 * code by {@link com.koodnairobi.rentaltracker.service.ItemService}, not by
 * the database.
 */
public enum ItemStatus {
    AVAILABLE,
    RENTED,
    UNLISTED;

    /** The exact lowercase text stored in the database column. */
    public String toDbValue() {
        return name().toLowerCase();
    }

    public static ItemStatus fromDbValue(String value) {
        return ItemStatus.valueOf(value.toUpperCase());
    }
}
