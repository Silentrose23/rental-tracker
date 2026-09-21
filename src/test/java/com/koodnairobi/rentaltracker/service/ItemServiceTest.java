package com.koodnairobi.rentaltracker.service;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.ItemStatus;
import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.infrastructure.Database;
import com.koodnairobi.rentaltracker.repository.ItemRepository;
import com.koodnairobi.rentaltracker.repository.UserRepository;
import com.koodnairobi.rentaltracker.service.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ItemServiceTest {

    private File dbFile;
    private Database database;
    private ItemService itemService;
    private User owner;

    @BeforeEach
    void setUp() throws Exception {
        dbFile = File.createTempFile("rental-tracker-test", ".db");
        dbFile.deleteOnExit();
        database = new Database(dbFile.getAbsolutePath());
        itemService = new ItemService(new ItemRepository(database.getConnection()));
        owner = new UserRepository(database.getConnection()).insert("owner", null);
    }

    @AfterEach
    void tearDown() {
        database.close();
        dbFile.delete();
    }

    @Test
    void listingAnItemSetsItToAvailable() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);

        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
    }

    @Test
    void listingWithoutANameIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> itemService.listItem(owner.getId(), "  ", "desc", 5.0));
    }

    @Test
    void delistMovesAnAvailableItemToUnlisted() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);

        Item delisted = itemService.delist(item);

        assertEquals(ItemStatus.UNLISTED, delisted.getStatus());
    }

    @Test
    void relistMovesAnUnlistedItemBackToAvailable() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Item delisted = itemService.delist(item);

        Item relisted = itemService.relist(delisted);

        assertEquals(ItemStatus.AVAILABLE, relisted.getStatus());
    }

    @Test
    void markRentedMovesAnAvailableItemToRented() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);

        Item rented = itemService.markRented(item);

        assertEquals(ItemStatus.RENTED, rented.getStatus());
    }

    @Test
    void aRentedItemCannotBeRentedAgain() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Item rented = itemService.markRented(item);

        assertThrows(InvalidStateTransitionException.class, () -> itemService.markRented(rented));
    }

    @Test
    void markReturnedGoesToAvailableWhenNotDelistedWhileOut() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Item rented = itemService.markRented(item);

        Item returned = itemService.markReturned(rented, false);

        assertEquals(ItemStatus.AVAILABLE, returned.getStatus());
    }

    @Test
    void markReturnedStaysUnlistedWhenDelistedWhileOut() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        Item rented = itemService.markRented(item);

        Item returned = itemService.markReturned(rented, true);

        assertEquals(ItemStatus.UNLISTED, returned.getStatus());
    }

    @Test
    void inventoryOfListsEveryItemRegardlessOfStatus() {
        Item item = itemService.listItem(owner.getId(), "Ladder", "6-step", 5.0);
        itemService.delist(item);

        List<Item> inventory = itemService.inventoryOf(owner.getId());

        assertEquals(1, inventory.size());
        assertEquals(ItemStatus.UNLISTED, inventory.get(0).getStatus());
    }
}
