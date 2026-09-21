-- Sample data for manual testing during development.
-- Run against rental-tracker.db once the app has created the schema, e.g.:
--   sqlite3 rental-tracker.db < sample-data.sql
--
-- Seeds one owner account, two renters, six listed items (the minimum the
-- deliverable requires), and a couple of rentals so "Confirm a return" has
-- something to show too.

INSERT INTO users (username, password) VALUES ('liisa', NULL);   -- id 1, the owner account
INSERT INTO users (username, password) VALUES ('meelis', NULL);  -- id 2, a renter
INSERT INTO users (username, password) VALUES ('kati', NULL);    -- id 3, a renter

INSERT INTO listed_items (owner_id, item_name, description, cost_per_day, status) VALUES
    (1, 'Ladder',            '6-step aluminium ladder',            5.00, 'available'),
    (1, 'Drill',             'Cordless drill with two batteries',  3.50, 'available'),
    (1, 'Tent',              '4-person dome tent',                 8.00, 'unlisted'),
    (1, 'Sander',            'Orbital sander',                     4.00, 'available'),
    (1, 'Chainsaw',          'Petrol chainsaw, 16-inch bar',       15.00, 'rented'),
    (1, 'Pressure washer',   'Electric, 1800 PSI',                 10.00, 'available');

-- A rental matching the chainsaw above (item_id 5), currently out.
INSERT INTO rentals (item_id, renter_id, start_time, end_time, returned_at, status) VALUES
    (5, 2, datetime('now', '-1 day'), datetime('now', '+2 days'), NULL, 'active');

-- A closed rental on the ladder, for history.
INSERT INTO rentals (item_id, renter_id, start_time, end_time, returned_at, status) VALUES
    (1, 3, datetime('now', '-10 days'), datetime('now', '-7 days'), datetime('now', '-8 days'), 'closed');
