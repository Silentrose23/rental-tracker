package com.koodnairobi.rentaltracker.service;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.ItemStatus;
import com.koodnairobi.rentaltracker.repository.ItemRepository;
import com.koodnairobi.rentaltracker.service.exception.InvalidStateTransitionException;

import java.util.List;

import static com.koodnairobi.rentaltracker.domain.ItemStatus.*;

/**
 * Enforces the item state machine and the rules for listing and delisting.
 * The only allowed moves are:
 * <pre>
 *   AVAILABLE -&gt; RENTED     (a rental is recorded)
 *   AVAILABLE -&gt; UNLISTED   (owner delists it)
 *   RENTED    -&gt; AVAILABLE  (the rental is returned)
 *   RENTED    -&gt; UNLISTED   (owner delists it while it's out; it stays
 *                            unlisted, not available, once returned)
 *   UNLISTED  -&gt; AVAILABLE  (owner relists it)
 * </pre>
 * Every other move is rejected here, in code, before it ever reaches the database.
 */
public class ItemService {

    private final ItemRepository itemRepository;

    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    public Item listItem(int ownerId, String name, String description, double costPerDay) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("An item needs a name");
        }
        if (costPerDay < 0) {
            throw new IllegalArgumentException("Cost per day cannot be negative");
        }
        return itemRepository.insert(ownerId, name.trim(), description, costPerDay);
    }

    public List<Item> inventoryOf(int ownerId) {
        return itemRepository.findByOwner(ownerId);
    }

    public List<Item> availableToRent(int ownerId) {
        return itemRepository.findAvailableByOwner(ownerId);
    }

    public Item delist(Item item) {
        requireTransition(item.getStatus(), UNLISTED);
        return itemRepository.updateStatus(item.getItemId(), UNLISTED);
    }

    public Item relist(Item item) {
        requireTransition(item.getStatus(), AVAILABLE);
        return itemRepository.updateStatus(item.getItemId(), AVAILABLE);
    }

    /** Called when a rental is recorded against this item. */
    Item markRented(Item item) {
        requireTransition(item.getStatus(), RENTED);
        return itemRepository.updateStatus(item.getItemId(), RENTED);
    }

    /**
     * Called when a rental on this item is returned. If the item was
     * delisted while it was out, it goes back to unlisted, not available.
     */
    Item markReturned(Item item, boolean wasDelistedWhileOut) {
        ItemStatus target = wasDelistedWhileOut ? UNLISTED : AVAILABLE;
        return itemRepository.updateStatus(item.getItemId(), target);
    }

    private void requireTransition(ItemStatus from, ItemStatus to) {
        boolean allowed = switch (from) {
            case AVAILABLE -> to == RENTED || to == UNLISTED;
            case RENTED -> to == AVAILABLE || to == UNLISTED;
            case UNLISTED -> to == AVAILABLE;
        };
        if (!allowed) {
            throw new InvalidStateTransitionException(
                    "Cannot move an item from " + from + " to " + to);
        }
    }
}
