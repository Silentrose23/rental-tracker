package com.koodnairobi.rentaltracker.repository;

import com.koodnairobi.rentaltracker.domain.Item;
import com.koodnairobi.rentaltracker.domain.ItemStatus;
import com.koodnairobi.rentaltracker.repository.exception.ConstraintViolationException;
import com.koodnairobi.rentaltracker.repository.exception.MappingException;
import com.koodnairobi.rentaltracker.repository.exception.NotFoundException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ItemRepository {

    private final Connection connection;

    public ItemRepository(Connection connection) {
        this.connection = connection;
    }

    public Item insert(int ownerId, String name, String description, double costPerDay) {
        String sql = "INSERT INTO listed_items (owner_id, item_name, description, cost_per_day, status) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, ownerId);
            statement.setString(2, name);
            statement.setString(3, description);
            statement.setDouble(4, costPerDay);
            statement.setString(5, ItemStatus.AVAILABLE.toDbValue());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new MappingException("Insert into listed_items did not return a generated id", null);
                }
                return findById(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException("Could not list item '" + name + "': " + e.getMessage(), e);
        }
    }

    public Item findById(int itemId) {
        String sql = "SELECT * FROM listed_items WHERE item_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, itemId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException("No item with id " + itemId);
                }
                return map(rs);
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to read item " + itemId, e);
        }
    }

    public List<Item> findByOwner(int ownerId) {
        String sql = "SELECT * FROM listed_items WHERE owner_id = ? ORDER BY item_id ASC";
        return queryList(sql, ownerId);
    }

    public List<Item> findAvailableByOwner(int ownerId) {
        String sql = "SELECT * FROM listed_items WHERE owner_id = ? AND status = 'available' ORDER BY item_id ASC";
        return queryList(sql, ownerId);
    }

    private List<Item> queryList(String sql, int ownerId) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ownerId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Item> items = new ArrayList<>();
                while (rs.next()) {
                    items.add(map(rs));
                }
                return items;
            }
        } catch (SQLException e) {
            throw new ConstraintViolationException("Failed to list items for owner " + ownerId, e);
        }
    }

    /** Updates only the status column and returns the refreshed item. */
    public Item updateStatus(int itemId, ItemStatus newStatus) {
        String sql = "UPDATE listed_items SET status = ? WHERE item_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newStatus.toDbValue());
            statement.setInt(2, itemId);
            int updated = statement.executeUpdate();
            if (updated == 0) {
                throw new NotFoundException("No item with id " + itemId + " to update");
            }
            return findById(itemId);
        } catch (SQLException e) {
            throw new ConstraintViolationException("Could not update status of item " + itemId, e);
        }
    }

    private Item map(ResultSet rs) {
        try {
            Timestamp createdAt = rs.getTimestamp("created_at");
            return new Item(
                    rs.getInt("item_id"),
                    rs.getInt("owner_id"),
                    rs.getString("item_name"),
                    rs.getString("description"),
                    rs.getDouble("cost_per_day"),
                    ItemStatus.fromDbValue(rs.getString("status")),
                    createdAt == null ? null : createdAt.toLocalDateTime()
            );
        } catch (SQLException | IllegalArgumentException e) {
            throw new MappingException("Could not map a row from 'listed_items' into an Item", e);
        }
    }
}
