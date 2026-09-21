package com.koodnairobi.rentaltracker.service;

import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.infrastructure.Database;
import com.koodnairobi.rentaltracker.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    private File dbFile;
    private Database database;
    private UserService userService;

    @BeforeEach
    void setUp() throws Exception {
        dbFile = File.createTempFile("rental-tracker-test", ".db");
        dbFile.deleteOnExit();
        database = new Database(dbFile.getAbsolutePath());
        userService = new UserService(new UserRepository(database.getConnection()));
    }

    @AfterEach
    void tearDown() {
        database.close();
        dbFile.delete();
    }

    @Test
    void firstLaunchCreatesTheAccount() {
        assertTrue(userService.isFirstLaunch());

        User account = userService.loadOrCreateAccount("liisa");

        assertEquals("liisa", account.getUsername());
        assertFalse(userService.isFirstLaunch());
    }

    @Test
    void secondRunLoadsTheSameAccountInsteadOfCreatingANewOne() {
        User firstRun = userService.loadOrCreateAccount("liisa");

        User secondRun = userService.loadOrCreateAccount("ignored-on-second-run");

        assertEquals(firstRun.getId(), secondRun.getId());
        assertEquals("liisa", secondRun.getUsername());
    }

    @Test
    void findOrCreateRenterReusesAnExistingUsername() {
        User first = userService.findOrCreateRenter("meelis");

        User second = userService.findOrCreateRenter("meelis");

        assertEquals(first.getId(), second.getId());
    }

    @Test
    void findOrCreateRenterCreatesANewUserForAnUnseenUsername() {
        User renter = userService.findOrCreateRenter("kati");

        assertEquals("kati", renter.getUsername());
        assertTrue(renter.getId() > 0);
    }
}
