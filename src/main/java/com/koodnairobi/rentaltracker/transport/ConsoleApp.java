package com.koodnairobi.rentaltracker.transport;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.Rental;
import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.domain.ItemStatus;
import com.koodnairobi.rentaltracker.repository.exception.RepositoryException;
import com.koodnairobi.rentaltracker.service.ItemService;
import com.koodnairobi.rentaltracker.service.RentalService;
import com.koodnairobi.rentaltracker.service.UserService;
import com.koodnairobi.rentaltracker.service.exception.InvalidStateTransitionException;
import com.koodnairobi.rentaltracker.service.exception.ItemUnavailableException;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

/**
 * The transport layer: everything the user sees and types. It only asks
 * questions and prints answers — every decision (can this item be rented,
 * what's its new status, who counts as the renter) is delegated to the
 * service layer.
 */
public class ConsoleApp {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner in;
    private final UserService userService;
    private final ItemService itemService;
    private final RentalService rentalService;

    private User account;

    public ConsoleApp(UserService userService, ItemService itemService, RentalService rentalService) {
        this.in = new Scanner(System.in);
        this.userService = userService;
        this.itemService = itemService;
        this.rentalService = rentalService;
    }

    public void run() {
        setUpAccount();

        boolean running = true;
        while (running) {
            printMainMenu();
            String choice = in.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> listItem();
                    case "2" -> viewInventory();
                    case "3" -> recordRental();
                    case "4" -> confirmReturn();
                    case "5" -> running = false;
                    default -> System.out.println("Please choose 1-5.");
                }
            } catch (RepositoryException | InvalidStateTransitionException
                     | ItemUnavailableException | IllegalArgumentException e) {
                System.out.println("Could not complete that: " + e.getMessage());
            }
        }
        System.out.println("Goodbye, " + account.getUsername() + ".");
    }

    private void setUpAccount() {
        if (userService.isFirstLaunch()) {
            System.out.println("Welcome! This looks like your first time here.");
            System.out.print("Choose a username: ");
            String username = in.nextLine().trim();
            account = userService.loadOrCreateAccount(username);
            System.out.println("Account created. Welcome, " + account.getUsername() + "!");
        } else {
            account = userService.loadOrCreateAccount(null);
            System.out.println("Welcome back, " + account.getUsername() + "!");
        }
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println("=== Rental tracker ===");
        System.out.println("1) List an item");
        System.out.println("2) View my inventory");
        System.out.println("3) Record a rental");
        System.out.println("4) Confirm a return");
        System.out.println("5) Exit");
        System.out.print("> ");
    }

    // ---- List an item -----------------------------------------------

    private void listItem() {
        System.out.print("Item name: ");
        String name = in.nextLine().trim();
        System.out.print("Description: ");
        String description = in.nextLine().trim();
        System.out.print("Cost per day: ");
        double cost = readDouble();

        Item item = itemService.listItem(account.getId(), name, description, cost);
        System.out.println("Listed '" + item.getName() + "' at " + item.getCostPerDay() + "/day.");
    }

    // ---- View my inventory --------------------------------------------

    private void viewInventory() {
        List<Item> items = itemService.inventoryOf(account.getId());
        if (items.isEmpty()) {
            System.out.println("You haven't listed anything yet.");
            return;
        }

        Pager<Item> pager = new Pager<>(items);
        while (true) {
            List<Item> page = pager.currentPage();
            System.out.println();
            System.out.println("=== My inventory ===");
            for (int i = 0; i < page.size(); i++) {
                Item it = page.get(i);
                System.out.printf("%d) %-15s %s%n", i + 1, it.getName(), it.getStatus().toDbValue());
            }
            int backOption = printPagingOptions(page.size(), pager);
            String choice = in.nextLine().trim();

            Integer picked = asIndexWithin(choice, page.size());
            if (picked != null) {
                openInventoryDetail(page.get(picked));
                items = itemService.inventoryOf(account.getId());
                pager = new Pager<>(items);
                continue;
            }
            if (!handlePagingChoice(choice, pager, backOption)) {
                return;
            }
        }
    }

    private void openInventoryDetail(Item item) {
        while (true) {
            System.out.println();
            System.out.println("=== " + item.getName() + " ===");
            System.out.println("description    " + item.getDescription());
            System.out.println("cost per day   " + item.getCostPerDay());
            System.out.println("status         " + item.getStatus().toDbValue());
            System.out.println("owner          " + account.getUsername());
            System.out.println("listed         " + format(item.getCreatedAt()));

            switch (item.getStatus()) {
                case AVAILABLE -> System.out.println("1) Delist\n2) Back to list");
                case UNLISTED -> System.out.println("1) Relist\n2) Back to list");
                case RENTED -> System.out.println("1) Back to list (return it first to delist)");
            }
            System.out.print("> ");
            String choice = in.nextLine().trim();

            if (item.getStatus() == ItemStatus.RENTED) {
                return;
            }
            if (choice.equals("1")) {
                item = item.getStatus() == ItemStatus.AVAILABLE
                        ? itemService.delist(item)
                        : itemService.relist(item);
                System.out.println("Status is now " + item.getStatus().toDbValue() + ".");
            } else {
                return;
            }
        }
    }

    // ---- Record a rental ------------------------------------------------

    private void recordRental() {
        List<Item> available = itemService.availableToRent(account.getId());
        if (available.isEmpty()) {
            System.out.println("Nothing is available to rent out right now.");
            return;
        }

        Pager<Item> pager = new Pager<>(available);
        while (true) {
            List<Item> page = pager.currentPage();
            System.out.println();
            System.out.println("=== Record a rental ===");
            for (int i = 0; i < page.size(); i++) {
                Item it = page.get(i);
                System.out.printf("%d) %-15s %.2f/day%n", i + 1, it.getName(), it.getCostPerDay());
            }
            int backOption = printPagingOptions(page.size(), pager);
            String choice = in.nextLine().trim();

            Integer picked = asIndexWithin(choice, page.size());
            if (picked != null) {
                rentItem(page.get(picked));
                return;
            }
            if (!handlePagingChoice(choice, pager, backOption)) {
                return;
            }
        }
    }

    private void rentItem(Item item) {
        System.out.print("Renter's name: ");
        String renterName = in.nextLine().trim();
        System.out.print("Duration in days: ");
        int days = readInt();

        Rental rental = rentalService.recordRental(item, renterName, days);
        System.out.println("Rented '" + item.getName() + "' to " + renterName
                + " until " + format(rental.getEndTime()) + ".");
    }

    // ---- Confirm a return -----------------------------------------------

    private void confirmReturn() {
        List<Rental> active = rentalService.activeRentals(account.getId());
        if (active.isEmpty()) {
            System.out.println("Nothing is currently out.");
            return;
        }

        Pager<Rental> pager = new Pager<>(active);
        while (true) {
            List<Rental> page = pager.currentPage();
            System.out.println();
            System.out.println("=== Confirm a return ===");
            for (int i = 0; i < page.size(); i++) {
                Rental r = page.get(i);
                Item item = itemService.inventoryOf(account.getId()).stream()
                        .filter(it -> it.getItemId() == r.getItemId())
                        .findFirst().orElseThrow();
                User renter = userService.findById(r.getRenterId());
                System.out.printf("%d) %-15s renter: %s (due %s)%n",
                        i + 1, item.getName(), renter.getUsername(), format(r.getEndTime()));
            }
            int backOption = printPagingOptions(page.size(), pager);
            String choice = in.nextLine().trim();

            Integer picked = asIndexWithin(choice, page.size());
            if (picked != null) {
                openReturnDetail(page.get(picked));
                active = rentalService.activeRentals(account.getId());
                pager = new Pager<>(active);
                continue;
            }
            if (!handlePagingChoice(choice, pager, backOption)) {
                return;
            }
        }
    }

    private void openReturnDetail(Rental rental) {
        Item item = itemService.inventoryOf(account.getId()).stream()
                .filter(it -> it.getItemId() == rental.getItemId())
                .findFirst().orElseThrow();
        User renter = userService.findById(rental.getRenterId());

        System.out.println();
        System.out.println("=== " + item.getName() + " ===");
        System.out.println("renter   " + renter.getUsername());
        System.out.println("start    " + format(rental.getStartTime()));
        System.out.println("end      " + format(rental.getEndTime()));
        System.out.println("status   " + rental.getStatus().toDbValue());
        System.out.println("1) Confirm return");
        System.out.println("2) Back to list");
        System.out.print("> ");
        String choice = in.nextLine().trim();

        if (choice.equals("1")) {
            rentalService.confirmReturn(rental);
            System.out.println("'" + item.getName() + "' marked as returned.");
        }
    }

    // ---- shared paging helpers -------------------------------------------

    /** Prints next/previous (when they exist) and a back-to-menu option; returns that option's number. */
    private int printPagingOptions(int pageSize, Pager<?> pager) {
        int option = pageSize + 1;
        int nextOption = -1, prevOption = -1;
        if (pager.hasNext()) {
            System.out.println(option + ") Next page");
            nextOption = option++;
        }
        if (pager.hasPrevious()) {
            System.out.println(option + ") Previous page");
            prevOption = option++;
        }
        System.out.println(option + ") Back to menu");
        return encodePaging(option, nextOption, prevOption);
    }

    // Packs back/next/previous option numbers into one int so we don't need extra fields.
    private int encodePaging(int backOption, int nextOption, int prevOption) {
        return backOption * 1_000_000 + Math.max(nextOption, 0) * 1000 + Math.max(prevOption, 0);
    }

    private boolean handlePagingChoice(String choice, Pager<?> pager, int encoded) {
        int backOption = encoded / 1_000_000;
        int nextOption = (encoded / 1000) % 1000;
        int prevOption = encoded % 1000;
        try {
            int n = Integer.parseInt(choice);
            if (n == backOption) {
                return false;
            }
            if (n == nextOption && nextOption != 0) {
                pager.next();
                return true;
            }
            if (n == prevOption && prevOption != 0) {
                pager.previous();
                return true;
            }
        } catch (NumberFormatException ignored) {
            // falls through to "invalid choice" below
        }
        System.out.println("Please choose one of the listed options.");
        return true;
    }

    private Integer asIndexWithin(String choice, int pageSize) {
        try {
            int n = Integer.parseInt(choice);
            if (n >= 1 && n <= pageSize) {
                return n - 1;
            }
        } catch (NumberFormatException ignored) {
            // not a plain item number
        }
        return null;
    }

    private String format(java.time.LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(TIMESTAMP_FORMAT);
    }

    private double readDouble() {
        while (true) {
            try {
                return Double.parseDouble(in.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.print("Please enter a number: ");
            }
        }
    }

    private int readInt() {
        while (true) {
            try {
                return Integer.parseInt(in.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.print("Please enter a whole number: ");
            }
        }
    }
}
