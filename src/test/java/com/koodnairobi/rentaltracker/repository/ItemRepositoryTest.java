package com.koodnairobi.rentaltracker.repository;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.ItemStatus;
import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.infrastructure.Database;
import com.koodnairobi.rentaltracker.repository.exception.NotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ItemRepositoryTest {

    private File dbFile;
    private Database database;
    private ItemRepository itemRepository;
    private User owner;

    @BeforeEach
    void setUp() throws Exception {
        dbFile = File.createTempFile("rental-tracker-test", ".db");
        dbFile.deleteOnExit();
        database = new Database(dbFile.getAbsolutePath());
        itemRepository = new ItemRepository(database.getConnection());
        owner = new UserRepository(database.getConnection()).insert("owner", null);
    }

    @AfterEach
    void tearDown() {
        database.close();
        dbFile.delete();
    }

    @Test
    void insertReturnsItemAsAvailableByDefault() {
        Item item = itemRepository.insert(owner.getId(), "Ladder", "6-step aluminium", 5.0);

        assertTrue(item.getItemId() > 0);
        assertEquals("Ladder", item.getName());
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
        assertEquals(5.0, item.getCostPerDay());
    }

    @Test
    void findByIdReturnsTheInsertedItem() {
        Item inserted = itemRepository.insert(owner.getId(), "Drill", "Cordless", 3.5);

        Item found = itemRepository.findById(inserted.getItemId());

        assertEquals(inserted.getItemId(), found.getItemId());
        assertEquals("Drill", found.getName());
    }

    @Test
    void findByIdThrowsNotFoundForMissingItem() {
        assertThrows(NotFoundException.class, () -> itemRepository.findById(999));
    }

    @Test
    void findByOwnerReturnsOnlyThatOwnersItems() {
        User otherOwner = new UserRepository(database.getConnection()).insert("someone-else", null);
        itemRepository.insert(owner.getId(), "Tent", "4-person", 8.0);
        itemRepository.insert(otherOwner.getId(), "Kayak", "Single seat", 12.0);

        List<Item> items = itemRepository.findByOwner(owner.getId());

        assertEquals(1, items.size());
        assertEquals("Tent", items.get(0).getName());
    }

    @Test
    void findAvailableByOwnerExcludesRentedAndUnlisted() {
        Item available = itemRepository.insert(owner.getId(), "Sander", "Orbital", 4.0);
        Item rented = itemRepository.insert(owner.getId(), "Chainsaw", "Petrol", 15.0);
        itemRepository.updateStatus(rented.getItemId(), ItemStatus.RENTED);

        List<Item> result = itemRepository.findAvailableByOwner(owner.getId());

        assertEquals(1, result.size());
        assertEquals(available.getItemId(), result.get(0).getItemId());
    }

    @Test
    void updateStatusChangesAndPersistsTheNewStatus() {


        Item item = itemRepository.insert(owner.getId(), "Pressure washer", "Electric", 10.0);

        Item updated = itemRepository.updateStatus(item.getItemId(), ItemStatus.UNLISTED);

        assertEquals(ItemStatus.UNLISTED, updated.getStatus());
        assertEquals(ItemStatus.UNLISTED, itemRepository.findById(item.getItemId()).getStatus());
    }

    @Test
    void updateStatusThrowsNotFoundForMissingItem() {
        assertThrows(NotFoundException.class, () -> itemRepository.updateStatus(999, ItemStatus.RENTED));
    }
    @Test
    void deliberateFailureForCiDemo() {
        assertEquals(1, 2);
    }
}
