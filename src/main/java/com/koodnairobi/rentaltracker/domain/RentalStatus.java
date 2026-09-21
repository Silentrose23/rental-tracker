package com.koodnairobi.rentaltracker.domain;

/** Whether a rental is still out (active) or has been returned (closed). */
public enum RentalStatus {
    ACTIVE,
    CLOSED;

    public String toDbValue() {
        return name().toLowerCase();
    }

    public static RentalStatus fromDbValue(String value) {
        return RentalStatus.valueOf(value.toUpperCase());
    }
}
