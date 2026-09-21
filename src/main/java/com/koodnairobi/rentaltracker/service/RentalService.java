package com.koodnairobi.rentaltracker.service;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.ItemStatus;
import com.koodnairobi.rentaltracker.domain.Rental;
import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.repository.ItemRepository;
import com.koodnairobi.rentaltracker.repository.RentalRepository;
import com.koodnairobi.rentaltracker.service.exception.ItemUnavailableException;

import java.time.LocalDateTime;
import java.util.List;

public class RentalService {

    private final RentalRepository rentalRepository;
    private final ItemRepository itemRepository;
    private final ItemService itemService;
    private final UserService userService;

    public RentalService(RentalRepository rentalRepository, ItemRepository itemRepository,
                          ItemService itemService, UserService userService) {
        this.rentalRepository = rentalRepository;
        this.itemRepository = itemRepository;
        this.itemService = itemService;
        this.userService = userService;
    }

    /**
     * Rents the given item out to a renter, identified by name, for the
     * given number of days. A renter who doesn't exist yet is created; an
     * existing one is reused. Only an available item can be rented.
     */
    public Rental recordRental(Item item, String renterName, int durationDays) {
        if (item.getStatus() != ItemStatus.AVAILABLE) {
            throw new ItemUnavailableException(
                    "'" + item.getName() + "' is " + item.getStatus().toDbValue() + " and cannot be rented");
        }
        if (durationDays <= 0) {
            throw new IllegalArgumentException("Duration must be at least 1 day");
        }

        User renter = userService.findOrCreateRenter(renterName);
        LocalDateTime start = LocalDateTime.now().withNano(0);
        LocalDateTime end = start.plusDays(durationDays);

        Rental rental = rentalRepository.insert(item.getItemId(), renter.getId(), start, end);
        itemService.markRented(item);
        return rental;
    }

    /** Every item the owner currently has out, earliest due date first. */
    public List<Rental> activeRentals(int ownerId) {
        return rentalRepository.findActiveByOwner(ownerId);
    }

    /**
     * Confirms a rental's return: closes the rental record and sends the
     * item back to available, unless it was delisted while it was out, in
     * which case it stays unlisted. The rental row itself is never deleted.
     */
    public Rental confirmReturn(Rental rental) {
        Item item = itemRepository.findById(rental.getItemId());
        boolean wasDelistedWhileOut = item.getStatus() == ItemStatus.UNLISTED;

        Rental closed = rentalRepository.close(rental.getRentalId(), LocalDateTime.now().withNano(0));
        itemService.markReturned(item, wasDelistedWhileOut);
        return closed;
    }
}
