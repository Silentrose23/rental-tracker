package com.koodnairobi.rentaltracker.service;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.ItemStatus;
import com.koodnairobi.rentaltracker.domain.Rental;
import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.infrastructure.Database;
import com.koodnairobi.rentaltracker.repository.ItemRepository;
import com.koodnairobi.rentaltracker.repository.RentalRepository;
import com.koodnairobi.rentaltracker.repository.UserRepository;
import com.koodnairobi.rentaltracker.service.exception.ItemUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RentalServiceTest {

    private File dbFile;
    private Database database;
    private RentalService rentalService;
    private ItemService itemService;
    private UserService userService;
    private ItemRepository itemRepository;
    private User owner;

    @BeforeEach
    void setUp() throws Exception {
        dbFile = File.createTempFile("rental-tracker-test", ".db");
        dbFile.deleteOnExit();
        database = new Database(dbFile.getAbsolutePath());

        UserRepository userRepository = new UserRepository(database.getConnection());
        itemRepository = new ItemRepository(database.getConnection());
        RentalRepository rentalRepository = new RentalRepository(database.getConnection());

        userService = new UserService(userRepository);
        itemService = new ItemService(itemRepository);
        rentalService = new RentalService(rentalRepository, itemRepository, itemService, userService);

        owner = userService.loadOrCreateAccount("owner");
    }

    @AfterEach
    void tearDown() {
        database.close();
        dbFile.delete();
    }

    @Test
    void recordingARentalSetsTheItemToRented() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);

        rentalService.recordRental(item, "meelis", 3);

        Item refreshed = itemRepository.findById(item.getItemId());
        assertEquals(ItemStatus.RENTED, refreshed.getStatus());
    }

    @Test
    void endTimeEqualsStartTimePlusDurationInDays() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);

        Rental rental = rentalService.recordRental(item, "meelis", 3);

        assertEquals(Duration.ofDays(3), Duration.between(rental.getStartTime(), rental.getEndTime()));
    }

    @Test
    void anAlreadyRentedItemCannotBeRentedAgain() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        rentalService.recordRental(item, "meelis", 3);
        Item rented = itemRepository.findById(item.getItemId());

        assertThrows(ItemUnavailableException.class,
                () -> rentalService.recordRental(rented, "kati", 2));
    }

    @Test
    void aDelistedItemCannotBeSelectedForRental() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Item delisted = itemService.delist(item);

        assertThrows(ItemUnavailableException.class,
                () -> rentalService.recordRental(delisted, "meelis", 3));
    }

    @Test
    void rentingToAnExistingUsernameReusesThatRecord() {
        Item first = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Item second = itemService.listItem(owner.getId(), "Drill", "Cordless", 3.0);

        Rental firstRental = rentalService.recordRental(first, "meelis", 3);
        Rental secondRental = rentalService.recordRental(second, "meelis", 2);

        assertEquals(firstRental.getRenterId(), secondRental.getRenterId());
    }

    @Test
    void confirmReturnSetsItemBackToAvailable() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Rental rental = rentalService.recordRental(item, "meelis", 3);

        rentalService.confirmReturn(rental);

        Item refreshed = itemRepository.findById(item.getItemId());
        assertEquals(ItemStatus.AVAILABLE, refreshed.getStatus());
    }

    @Test
    void confirmReturnLeavesItemUnlistedIfItWasDelistedWhileOut() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Rental rental = rentalService.recordRental(item, "meelis", 3);
        // Owner delists it while it's still out with the renter.
        Item rentedButDelisted = itemService.delist(itemRepository.findById(item.getItemId()));
        assertEquals(ItemStatus.UNLISTED, rentedButDelisted.getStatus());

        rentalService.confirmReturn(rental);

        Item refreshed = itemRepository.findById(item.getItemId());
        assertEquals(ItemStatus.UNLISTED, refreshed.getStatus());
    }

    @Test
    void confirmReturnClosesTheRentalRecordRatherThanDeletingIt() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Rental rental = rentalService.recordRental(item, "meelis", 3);

        Rental closed = rentalService.confirmReturn(rental);

        assertNotNull(closed.getReturnedAt());
        assertEquals(rental.getRentalId(), closed.getRentalId());
    }

    @Test
    void activeRentalsListsOnlyWhatIsCurrentlyOut() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Rental rental = rentalService.recordRental(item, "meelis", 3);

        List<Rental> beforeReturn = rentalService.activeRentals(owner.getId());
        rentalService.confirmReturn(rental);
        List<Rental> afterReturn = rentalService.activeRentals(owner.getId());

        assertEquals(1, beforeReturn.size());
        assertEquals(0, afterReturn.size());
    }
}
