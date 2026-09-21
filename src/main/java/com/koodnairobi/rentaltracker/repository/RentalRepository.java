package com.koodnairobi.rentaltracker.repository;

import com.koodnairobi.rentaltracker.domain.Rental;
import com.koodnairobi.rentaltracker.domain.RentalStatus;
import com.koodnairobi.rentaltracker.repository.exception.ConstraintViolationException;
import com.koodnairobi.rentaltracker.repository.exception.MappingException;
import com.koodnairobi.rentaltracker.repository.exception.NotFoundException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RentalRepository {

    private final Connection connection;

    public RentalRepository(Connection connection) {
        this.connection = connection;
    }

    public Rental insert(int itemId, int renterId, LocalDateTime startTime, LocalDateTime endTime) {
        String sql = "INSERT INTO rentals (item_id, renter_id, start_time, end_time, status) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, itemId);
            statement.setInt(2, renterId);
            statement.setTimestamp(3, Timestamp.valueOf(startTime));
            statement.setTimestamp(4, Timestamp.valueOf(endTime));
            statement.setString(5, RentalStatus.ACTIVE.toDbValue());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new MappingException("Insert into rentals did not return a generated id", null);
                }
                return findById(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException(
                    "Could not create rental for item " + itemId + ": " + e.getMessage(), e);
        }
    }

    public Rental findById(int rentalId) {
        String sql = "SELECT * FROM rentals WHERE rental_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, rentalId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException("No rental with id " + rentalId);
                }
                return map(rs);
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to read rental " + rentalId, e);
        }
    }

    /** The active rental for an item, if it currently has one out. */
    public Rental findActiveByItem(int itemId) {
        String sql = "SELECT * FROM rentals WHERE item_id = ? AND status = 'active' LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, itemId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException("No active rental for item " + itemId);
                }
                return map(rs);
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to look up active rental for item " + itemId, e);
        }
    }

    /** Every rental currently out for items owned by the given owner, earliest due date first. */
    public List<Rental> findActiveByOwner(int ownerId) {
        String sql = """
                SELECT r.* FROM rentals r
                JOIN listed_items i ON i.item_id = r.item_id
                WHERE i.owner_id = ? AND r.status = 'active'
                ORDER BY r.end_time ASC
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Rental> rentals = new ArrayList<>();
                while (rs.next()) {
                    rentals.add(map(rs));
                }
                return rentals;
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to list active rentals for owner " + ownerId, e);
        }
    }

    /** Closes a rental: sets status to closed and stamps the return time. */
    public Rental close(int rentalId, LocalDateTime returnedAt) {
        String sql = "UPDATE rentals SET status = ?, returned_at = ? WHERE rental_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, RentalStatus.CLOSED.toDbValue());
            statement.setTimestamp(2, Timestamp.valueOf(returnedAt));
            statement.setInt(3, rentalId);
            int updated = statement.executeUpdate();
            if (updated == 0) {
                throw new NotFoundException("No rental with id " + rentalId + " to close");
            }
            return findById(rentalId);
        } catch (SQLException e) {
            throw new ConstraintViolationException("Could not close rental " + rentalId, e);
        }
    }

    private Rental map(ResultSet rs) {
        try {
            Timestamp returnedAt = rs.getTimestamp("returned_at");
            return new Rental(
                    rs.getInt("rental_id"),
                    rs.getInt("item_id"),
                    rs.getInt("renter_id"),
                    rs.getTimestamp("start_time").toLocalDateTime(),
                    rs.getTimestamp("end_time").toLocalDateTime(),
                    returnedAt == null ? null : returnedAt.toLocalDateTime(),
                    RentalStatus.fromDbValue(rs.getString("status"))
            );
        } catch (SQLException | IllegalArgumentException e) {
            throw new MappingException("Could not map a row from 'rentals' into a Rental", e);
        }
    }
}
