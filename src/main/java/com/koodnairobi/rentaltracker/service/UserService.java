package com.koodnairobi.rentaltracker.service;

import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.repository.UserRepository;

/**
 * Owns account and renter identity. This is where "first launch creates the
 * account, every later run loads it" and "renting to an existing username
 * reuses that record" are decided.
 */
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * On first launch (no account yet), creates and returns a new account
     * for the given username. On every later run, ignores the argument and
     * returns the existing account instead of creating a second one.
     */
    public User loadOrCreateAccount(String usernameIfFirstLaunch) {
        if (userRepository.hasAnyUser()) {
            return userRepository.findOwnerAccount();
        }
        return userRepository.insert(usernameIfFirstLaunch, null);
    }

    public boolean isFirstLaunch() {
        return !userRepository.hasAnyUser();
    }

    /** Finds the renter with this username, or creates them if this is the first time they're used. */
    public User findOrCreateRenter(String username) {
        return userRepository.findByUsername(username)
                .orElseGet(() -> userRepository.insert(username, null));
    }

    /** Looks a user up by id — used to display a renter's username on a rental record. */
    public User findById(int userId) {
        return userRepository.findById(userId);
    }
}
