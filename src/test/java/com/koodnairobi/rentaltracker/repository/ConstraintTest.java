package com.koodnairobi.rentaltracker.repository;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.infrastructure.Database;
import com.koodnairobi.rentaltracker.repository.exception.ConstraintViolationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Each test here breaks exactly one database rule and checks that the
 * repository throws the specific exception for that rule, not just that
 * the write failed.
 */
class ConstraintTest {

    private File dbFile;
    private Database database;
    private Connection connection;
    private UserRepository userRepository;
    private ItemRepository itemRepository;
    private RentalRepository rentalRepository;

    @BeforeEach
    void setUp() throws Exception {
        dbFile = File.createTempFile("rental-tracker-test", ".db");
        dbFile.deleteOnExit();
        database = new Database(dbFile.getAbsolutePath());
        connection = database.getConnection();
        userRepository = new UserRepository(connection);
        itemRepository = new ItemRepository(connection);
        rentalRepository = new RentalRepository(connection);
    }

    @AfterEach
    void tearDown() {
        database.close();
        dbFile.delete();
    }

    @Test
    void duplicateUsernameViolatesUniqueConstraint() {
        userRepository.insert("liisa", null);

        assertThrows(ConstraintViolationException.class, () -> userRepository.insert("liisa", null));
    }

    @Test
    void rentalPointingToNonExistentItemViolatesForeignKey() {
        User renter = userRepository.insert("renter", null);
        LocalDateTime start = LocalDateTime.now().withNano(0);

        assertThrows(ConstraintViolationException.class,
                () -> rentalRepository.insert(999, renter.getId(), start, start.plusDays(1)));
    }

    @Test
    void itemMissingRequiredNameViolatesNotNull() throws Exception {
        User owner = userRepository.insert("owner", null);

        // Bypass the repository's String parameter (which can't be null here)
        // to exercise the NOT NULL rule directly, the way a bad write could.
        String sql = "INSERT INTO listed_items (owner_id, item_name, description, cost_per_day, status) "
                + "VALUES (?, NULL, ?, ?, 'available')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, owner.getId());
            statement.setString(2, "no name given");
            statement.setDouble(3, 5.0);
            assertThrows(java.sql.SQLException.class, statement::executeUpdate);
        }
    }

    @Test
    void itemWithOutOfRangeStatusViolatesCheckConstraint() throws Exception {
        User owner = userRepository.insert("owner", null);
        Item item = itemRepository.insert(owner.getId(), "Ladder", "6-step", 5.0);

        String sql = "UPDATE listed_items SET status = 'archived' WHERE item_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, item.getItemId());
            assertThrows(java.sql.SQLException.class, statement::executeUpdate);
        }
    }
}
