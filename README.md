# Rental tracker

A command-line app for keeping track of things you own and rent out —
listing items, seeing what's rented, and confirming when they come back —
built for the Kood Nairobi "Rental tracker" project.

It exists because doing this from memory doesn't scale: after a few
rentals you can't remember whether the ladder came back or which rental is
overdue. This app is the database that remembers for you.

## Requirements

- Java 17 or newer
- Maven 3.8+

## Running it

```bash
mvn clean package
java -jar target/rental-tracker.jar
```

A `rental-tracker.db` SQLite file is created next to the jar on first run,
and reused on every run after that — that's where your account, listings,
and rental history live.

To try it against pre-populated data instead of starting empty, run the app
once (so the schema exists), stop it, then load the sample data before
starting it again:

```bash
sqlite3 rental-tracker.db < sample-data.sql
```

## Running the tests

```bash
mvn test
```

This also generates a JaCoCo coverage report at
`target/site/jacoco/index.html`.

## Architecture

The code is split into five layers, each with exactly one job, so a change
in one (say, swapping SQLite for another database) never forces a change in
the ones above it:

```
transport/      menus, prompts, and detail views — talks to the user
    |
    v
service/        business rules and the item state machine — decides
    |
    v
repository/     the only code that runs SQL — talks to the database
    |
    v
infrastructure/ opens and owns the JDBC connection
```

`domain/` (User, Item, Rental, and their status enums) sits beside all of
them — it's the plain data every layer passes around.

**Why it's enforced, not just organised this way:** each class only
constructs or receives the objects from the layer directly below it.
`ConsoleApp` (transport) is given `UserService`, `ItemService`, and
`RentalService` — it never sees a `Connection` or a repository. The
repositories are the only classes with `import java.sql.*` for anything
beyond exception types, so `grep -r "java.sql" src/main/java` outside
`repository/` and `infrastructure/` turns up nothing. `Main` is the one
class that constructs every layer and wires them together; nowhere else
does that happen.

### Package layout

```
com.koodnairobi.rentaltracker
├── Main.java                  wires the layers together and starts the app
├── domain/                    User, Item, Rental, ItemStatus, RentalStatus
├── infrastructure/
│   └── Database.java          opens the SQLite file, creates the schema
├── repository/
│   ├── UserRepository.java
│   ├── ItemRepository.java
│   ├── RentalRepository.java
│   └── exception/             DatabaseConnectionException, ConstraintViolationException,
│                               NotFoundException, MappingException
├── service/
│   ├── UserService.java       account creation/loading, renter lookup
│   ├── ItemService.java       the item state machine, listing/delisting
│   ├── RentalService.java     renting and returning
│   └── exception/             InvalidStateTransitionException, ItemUnavailableException
└── transport/
    ├── ConsoleApp.java        the menu loop and every screen
    └── Pager.java             shared 5-per-page pagination
```

### The item state machine

An item only moves between states the way `ItemService.requireTransition`
allows — checked in code before any database write, not left to the
database's `CHECK` constraint alone:

```
AVAILABLE --(rented)-->  RENTED
AVAILABLE --(delisted)-->  UNLISTED
RENTED    --(returned)-->  AVAILABLE
RENTED    --(delisted while out)-->  UNLISTED
UNLISTED  --(relisted)-->  AVAILABLE
```

Delisting an item that's still out doesn't fail — it's allowed, and the
item simply doesn't go back to `available` when it's returned; it stays
`unlisted` until the owner relists it. Any move not on this list throws
`InvalidStateTransitionException`.

### Database exception handling

Every repository method wraps its JDBC call and translates whatever went
wrong into one of four typed exceptions, defined in
`repository/exception/`:

| Exception                      | When it's thrown                                           |
|---------------------------------|--------------------------------------------------------------|
| `DatabaseConnectionException`   | the database file itself won't open                         |
| `ConstraintViolationException`  | a write breaks NOT NULL, UNIQUE, CHECK, or a foreign key     |
| `NotFoundException`             | a query expected a row and got none                         |
| `MappingException`              | a row came back but wouldn't map into its domain object      |

All four extend a common `RepositoryException`, so `ConsoleApp` can catch
one type at the top of its menu loop, print a message, and return to the
menu — the app never crashes on a bad write or a missing row, and no layer
above the repository ever has to know JDBC exists.

## Database schema

See [`docs/er-diagram.md`](docs/er-diagram.md) for the full ER diagram and
notes on why `users` holds both the owner account and every renter.

## Testing approach

Tests run against a real, temporary SQLite file per test (created in
`@BeforeEach`, deleted in `@AfterEach`) — never a mock — and check the
database directly rather than trusting a method's return value alone.

- `repository/*Test.java` — CRUD straight against each repository: insert,
  find by id and by filter, update status, including inputs that should
  fail cleanly (a missing id) rather than crash.
- `repository/ConstraintTest.java` — one test per database rule (UNIQUE,
  a bad foreign key, NOT NULL, an out-of-range CHECK value), each asserting
  the specific exception thrown for that rule.
- `service/*Test.java` — the state machine and business rules, exercised
  through `UserService`, `ItemService`, and `RentalService`: first-launch
  account creation vs. loading an existing one, every state transition,
  renting to an existing username reusing that record, and an already-rented
  or delisted item being rejected.

## Branch Protection Test

This change is being submitted through a pull request.
