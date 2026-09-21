package com.koodnairobi.rentaltracker.domain;

import java.time.LocalDateTime;

/** One listing: something an owner has made available to rent out. */
public class Item {

    private final int itemId;
    private final int ownerId;
    private final String name;
    private final String description;
    private final double costPerDay;
    private final ItemStatus status;
    private final LocalDateTime createdAt;

    public Item(int itemId, int ownerId, String name, String description,
                double costPerDay, ItemStatus status, LocalDateTime createdAt) {
        this.itemId = itemId;
        this.ownerId = ownerId;
        this.name = name;
        this.description = description;
        this.costPerDay = costPerDay;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getItemId() {
        return itemId;
    }

    public int getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getCostPerDay() {
        return costPerDay;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** Returns a copy of this item with a different status. */
    public Item withStatus(ItemStatus newStatus) {
        return new Item(itemId, ownerId, name, description, costPerDay, newStatus, createdAt);
    }
}
