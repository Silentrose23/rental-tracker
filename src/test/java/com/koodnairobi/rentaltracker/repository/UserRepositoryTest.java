package com.koodnairobi.rentaltracker.repository;

import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.infrastructure.Database;
import com.koodnairobi.rentaltracker.repository.exception.NotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class UserRepositoryTest {

    private File dbFile;
    private Database database;
    private UserRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        dbFile = File.createTempFile("rental-tracker-test", ".db");
        dbFile.deleteOnExit();
        database = new Database(dbFile.getAbsolutePath());
        repository = new UserRepository(database.getConnection());
    }

    @AfterEach
    void tearDown() {
        database.close();
        dbFile.delete();
    }

    @Test
    void insertReturnsUserWithGeneratedIdAndTimestamp() {
        User user = repository.insert("liisa", null);

        assertTrue(user.getId() > 0);
        assertEquals("liisa", user.getUsername());
        assertNotNull(user.getCreatedAt());
    }

    @Test
    void findByIdReturnsTheInsertedUser() {
        User inserted = repository.insert("meelis", null);

        User found = repository.findById(inserted.getId());

        assertEquals(inserted.getId(), found.getId());
        assertEquals("meelis", found.getUsername());
    }

    @Test
    void findByIdThrowsNotFoundForMissingId() {
        assertThrows(NotFoundException.class, () -> repository.findById(999));
    }

    @Test
    void findByUsernameIsEmptyWhenNoSuchUser() {
        Optional<User> result = repository.findByUsername("nobody");
        assertTrue(result.isEmpty());
    }

    @Test
    void findByUsernameFindsAnExistingUser() {
        repository.insert("kati", null);

        Optional<User> result = repository.findByUsername("kati");

        assertTrue(result.isPresent());
        assertEquals("kati", result.get().getUsername());
    }

    @Test
    void hasAnyUserIsFalseBeforeAnyAccountExists() {
        assertFalse(repository.hasAnyUser());
    }

    @Test
    void hasAnyUserIsTrueAfterAnAccountIsCreated() {
        repository.insert("owner", null);
        assertTrue(repository.hasAnyUser());
    }

    @Test
    void findOwnerAccountReturnsTheFirstUserCreated() {
        User first = repository.insert("owner", null);
        repository.insert("renter", null);

        User owner = repository.findOwnerAccount();

        assertEquals(first.getId(), owner.getId());
    }
}
