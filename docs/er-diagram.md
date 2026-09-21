# Entity-relationship diagram

Three tables: `users`, `listed_items`, and `rentals`. An owner (a row in
`users`) lists items; a renter (also a row in `users`) rents them. A rental
row links exactly one item to exactly one renter for one period.

```mermaid
erDiagram
    USERS ||--o{ LISTED_ITEMS : owns
    USERS ||--o{ RENTALS : rents_as
    LISTED_ITEMS ||--o{ RENTALS : "is rented via"

    USERS {
        INTEGER id PK "AUTOINCREMENT"
        TEXT username "NOT NULL, UNIQUE"
        TEXT password "nullable, unused in this project"
        DATETIME created_at "NOT NULL, DEFAULT CURRENT_TIMESTAMP"
    }

    LISTED_ITEMS {
        INTEGER item_id PK "AUTOINCREMENT"
        INTEGER owner_id FK "-> users.id, NOT NULL"
        TEXT item_name "NOT NULL"
        TEXT description "nullable"
        REAL cost_per_day "NOT NULL"
        TEXT status "NOT NULL, CHECK IN (available, rented, unlisted)"
        DATETIME created_at "NOT NULL, DEFAULT CURRENT_TIMESTAMP"
    }

    RENTALS {
        INTEGER rental_id PK "AUTOINCREMENT"
        INTEGER item_id FK "-> listed_items.item_id, NOT NULL"
        INTEGER renter_id FK "-> users.id, NOT NULL"
        DATETIME start_time "NOT NULL"
        DATETIME end_time "NOT NULL"
        DATETIME returned_at "nullable, set on return"
        TEXT status "NOT NULL, CHECK IN (active, closed)"
    }
```

## Notes

- `users` serves two roles in this single-user project: it holds the one
  owner account (the first row ever inserted) and every renter created the
  first time their name is used in "Record a rental". Both are the same
  table because a renter today could plausibly be the account owner on a
  different machine in the multi-user version of this app.
- `listed_items.status` and `rentals.status` are constrained twice: once by
  the database `CHECK`, and independently by the state machines in
  `ItemService` and `RentalService`, so an illegal move is rejected in code
  before it ever reaches SQL.
- Rental rows are never deleted — `confirmReturn` only updates `status` and
  `returned_at` — so the table doubles as the full rental history.
