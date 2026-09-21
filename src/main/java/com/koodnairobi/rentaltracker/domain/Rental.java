package com.koodnairobi.rentaltracker.domain;

import java.time.LocalDateTime;

/** One rental: an item on loan to a renter for a fixed period. */
public class Rental {

    private final int rentalId;
    private final int itemId;
    private final int renterId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final LocalDateTime returnedAt;
    private final RentalStatus status;

    public Rental(int rentalId, int itemId, int renterId, LocalDateTime startTime,
                  LocalDateTime endTime, LocalDateTime returnedAt, RentalStatus status) {
        this.rentalId = rentalId;
        this.itemId = itemId;
        this.renterId = renterId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.returnedAt = returnedAt;
        this.status = status;
    }

    public int getRentalId() {
        return rentalId;
    }

    public int getItemId() {
        return itemId;
    }

    public int getRenterId() {
        return renterId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public LocalDateTime getReturnedAt() {
        return returnedAt;
    }

    public RentalStatus getStatus() {
        return status;
    }
}
