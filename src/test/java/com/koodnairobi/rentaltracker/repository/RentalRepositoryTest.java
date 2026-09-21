package com.koodnairobi.rentaltracker.repository;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.Rental;
import com.koodnairobi.rentaltracker.domain.RentalStatus;
import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.infrastructure.Database;
import com.koodnairobi.rentaltracker.repository.exception.NotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RentalRepositoryTest {

    private File dbFile;
    private Database database;
    private RentalRepository rentalRepository;
    private User owner;
    private User renter;
    private Item item;

    @BeforeEach
    void setUp() throws Exception {
        dbFile = File.createTempFile("rental-tracker-test", ".db");
        dbFile.deleteOnExit();
        database = new Database(dbFile.getAbsolutePath());
        rentalRepository = new RentalRepository(database.getConnection());

        UserRepository userRepository = new UserRepository(database.getConnection());
        owner = userRepository.insert("owner", null);
        renter = userRepository.insert("renter", null);

        ItemRepository itemRepository = new ItemRepository(database.getConnection());
        item = itemRepository.insert(owner.getId(), "Ladder", "6-step", 5.0);
    }

    @AfterEach
    void tearDown() {
        database.close();
        dbFile.delete();
    }

    @Test
    void insertCreatesAnActiveRental() {
        LocalDateTime start = LocalDateTime.now().withNano(0);
        LocalDateTime end = start.plusDays(3);

        Rental rental = rentalRepository.insert(item.getItemId(), renter.getId(), start, end);

        assertTrue(rental.getRentalId() > 0);
        assertEquals(RentalStatus.ACTIVE, rental.getStatus());
        assertNull(rental.getReturnedAt());
        assertEquals(end, rental.getEndTime());
    }

    @Test
    void findByIdReturnsTheInsertedRental() {
        LocalDateTime start = LocalDateTime.now().withNano(0);
        Rental inserted = rentalRepository.insert(item.getItemId(), renter.getId(), start, start.plusDays(2));

        Rental found = rentalRepository.findById(inserted.getRentalId());

        assertEquals(inserted.getRentalId(), found.getRentalId());
    }

    @Test
    void findByIdThrowsNotFoundForMissingRental() {
        assertThrows(NotFoundException.class, () -> rentalRepository.findById(999));
    }

    @Test
    void findActiveByItemFindsTheOpenRental() {
        LocalDateTime start = LocalDateTime.now().withNano(0);
        Rental inserted = rentalRepository.insert(item.getItemId(), renter.getId(), start, start.plusDays(1));

        Rental active = rentalRepository.findActiveByItem(item.getItemId());

        assertEquals(inserted.getRentalId(), active.getRentalId());
    }

    @Test
    void findActiveByOwnerOrdersByEndTimeAscending() {
        LocalDateTime start = LocalDateTime.now().withNano(0);
        ItemRepository itemRepository = new ItemRepository(database.getConnection());
        Item secondItem = itemRepository.insert(owner.getId(), "Drill", "Cordless", 3.0);

        Rental dueLater = rentalRepository.insert(item.getItemId(), renter.getId(), start, start.plusDays(5));
        Rental dueSooner = rentalRepository.insert(secondItem.getItemId(), renter.getId(), start, start.plusDays(1));

        List<Rental> active = rentalRepository.findActiveByOwner(owner.getId());

        assertEquals(2, active.size());
        assertEquals(dueSooner.getRentalId(), active.get(0).getRentalId());
        assertEquals(dueLater.getRentalId(), active.get(1).getRentalId());
    }

    @Test
    void closeSetsStatusClosedAndStampsReturnTime() {
        LocalDateTime start = LocalDateTime.now().withNano(0);
        Rental rental = rentalRepository.insert(item.getItemId(), renter.getId(), start, start.plusDays(2));
        LocalDateTime returnedAt = start.plusDays(1);

        Rental closed = rentalRepository.close(rental.getRentalId(), returnedAt);

        assertEquals(RentalStatus.CLOSED, closed.getStatus());
        assertEquals(returnedAt, closed.getReturnedAt());
    }

    @Test
    void closeThrowsNotFoundForMissingRental() {
        assertThrows(NotFoundException.class, () -> rentalRepository.close(999, LocalDateTime.now()));
    }
}
