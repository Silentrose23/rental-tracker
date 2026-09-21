package com.koodnairobi.rentaltracker.repository;

import com.koodnairobi.rentaltracker.domain.User;
import com.koodnairobi.rentaltracker.repository.exception.ConstraintViolationException;
import com.koodnairobi.rentaltracker.repository.exception.MappingException;
import com.koodnairobi.rentaltracker.repository.exception.NotFoundException;

import java.sql.*;
import java.util.Optional;

public class UserRepository {

    private final Connection connection;

    public UserRepository(Connection connection) {
        this.connection = connection;
    }

    /** Inserts a new user and returns it with its generated id and timestamp. */
    public User insert(String username, String password) {
        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, username);
            if (password == null) {
                statement.setNull(2, Types.VARCHAR);
            } else {
                statement.setString(2, password);
            }
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new MappingException("Insert into users did not return a generated id", null);
                }
                return findById(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw wrapWriteFailure(e, "insert user '" + username + "'");
        }
    }

    /** Looks up a user by id. Throws {@link NotFoundException} if none exists. */
    public User findById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException("No user with id " + id);
                }
                return map(rs);
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to read user " + id, e);
        }
    }

    /** Looks up a user by username. Empty if no such user exists. */
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to look up user '" + username + "'", e);
        }
    }

    /** True if any account row exists yet (used to decide first-launch vs. later runs). */
    public boolean hasAnyUser() {
        String sql = "SELECT COUNT(*) AS total FROM users";
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            rs.next();
            return rs.getInt("total") > 0;
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to check for an existing account", e);
        }
    }

    /** Returns the first account row created — the app's single owner. */
    public User findOwnerAccount() {
        String sql = "SELECT * FROM users ORDER BY id ASC LIMIT 1";
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            if (!rs.next()) {
                throw new NotFoundException("No account has been created yet");
            }
            return map(rs);
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to load the account", e);
        }
    }

    private User map(ResultSet rs) {
        try {
            Timestamp createdAt = rs.getTimestamp("created_at");
            return new User(
                    rs.getInt("id"),
                    rs.getString("username"),
                    rs.getString("password"),
                    createdAt == null ? null : createdAt.toLocalDateTime()
            );
        } catch (SQLException e) {
            throw new MappingException("Could not map a row from 'users' into a User", e);
        }
    }

    private ConstraintViolationException wrapWriteFailure(SQLException e, String action) {
        return new ConstraintViolationException("Could not " + action + ": " + e.getMessage(), e);
    }
}
