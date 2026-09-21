package com.koodnairobi.rentaltracker;

import com.koodnairobi.rentaltracker.infrastructure.Database;
import com.koodnairobi.rentaltracker.repository.ItemRepository;
import com.koodnairobi.rentaltracker.repository.RentalRepository;
import com.koodnairobi.rentaltracker.repository.UserRepository;
import com.koodnairobi.rentaltracker.repository.exception.RepositoryException;
import com.koodnairobi.rentaltracker.service.ItemService;
import com.koodnairobi.rentaltracker.service.RentalService;
import com.koodnairobi.rentaltracker.service.UserService;
import com.koodnairobi.rentaltracker.transport.ConsoleApp;

public final class Main {

    private static final String DB_FILE = "rental-tracker.db";

    private Main() {
    }

    public static void main(String[] args) {
        try (Database database = new Database(DB_FILE)) {
            UserRepository userRepository = new UserRepository(database.getConnection());
            ItemRepository itemRepository = new ItemRepository(database.getConnection());
            RentalRepository rentalRepository = new RentalRepository(database.getConnection());

            UserService userService = new UserService(userRepository);
            ItemService itemService = new ItemService(itemRepository);
            RentalService rentalService = new RentalService(rentalRepository, itemRepository, itemService, userService);

            new ConsoleApp(userService, itemService, rentalService).run();
        } catch (RepositoryException e) {
            System.err.println("Could not start the app: " + e.getMessage());
            System.exit(1);
        }
    }
}
