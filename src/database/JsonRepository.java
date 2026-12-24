package database;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * DESIGN PATTERN: Singleton. Private constructor and getInstance(): the whole system shares one database object.
 * DESIGN PATTERN: Observer (Subject). After every saved change it notifies the registered screens.
 */
public final class JsonRepository {
    private static JsonRepository instance;
    private final List<DatabaseObserver> observers = new ArrayList<>();
    private final Path filePath;
    private final ObjectMapper mapper;
    private Database database;
    private boolean inTransaction;

    // Compound actions (including macros) publish one write and one observer notification.
    public void transaction(java.util.function.Consumer<Database> action) {
        synchronized (this) {
            if (inTransaction) throw new IllegalStateException("Nested transaction.");
            inTransaction = true;
            try {
                action.accept(database);
                save(database);
            } catch (RuntimeException error) {
                database = load();
                throw error;
            } finally {
                inTransaction = false;
            }
        }
        notifyObservers();
    }

    public static synchronized JsonRepository getInstance() {
        if (instance == null) instance = new JsonRepository(Paths.get(System.getProperty("team24.data", "data"), "database.json"));
        return instance;
    }

    private JsonRepository(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath).toAbsolutePath();
        this.mapper = new ObjectMapper();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS); // CashPayment has no fields
        this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.mapper.registerModule(new JavaTimeJsonModule());

        // Save the private fields of every class, so the model classes need no JSON annotations
        this.mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.NONE);
        this.mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        this.mapper.setVisibility(PropertyAccessor.CREATOR, JsonAutoDetect.Visibility.ANY);

        // Polymorphic typing so polymorphic interface fields like IPaymentStrategy persist correctly
        this.mapper.activateDefaultTyping(
                com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator.builder()
                        .allowIfSubType("database.").allowIfSubType("donation.")
                        .allowIfSubType("volunteer.").allowIfSubType("beneficiary.")
                        .allowIfSubType(communication.model.Message.class)
                        .allowIfSubType(java.util.LinkedHashMap.class)
                        .allowIfSubType(java.util.ArrayList.class)
                        .allowIfSubType(java.util.Date.class).build(),
                ObjectMapper.DefaultTyping.NON_FINAL
        );

        this.database = load();
    }

    private Database load() {
        File file = filePath.toFile();

        // If file does not exist, create a fresh Database and save it
        if (!file.exists()) {
            System.out.println("No existing database found. Creating new JSON database at: " + filePath);
            Database newDb = new Database();
            save(newDb);
            return newDb;
        }

        // Persistent Load: Read existing JSON data from file into memory
        try {
            Database loadedDb = mapper.readValue(file, Database.class);
            System.out.println("Successfully loaded persistent database from: " + filePath);
            return Objects.requireNonNull(loadedDb, "Empty database");
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read " + filePath + ". Original file preserved.", e);
        }
    }

    // Finish serializing before replacing the last good file.
    private void save(Database db) {
        try {
            Files.createDirectories(filePath.getParent());
            Path temp = Files.createTempFile(filePath.getParent(), "database-", ".tmp");
            try {
                mapper.writeValue(temp.toFile(), db);
                try {
                    Files.move(temp, filePath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(temp, filePath, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save " + filePath, e);
        }
    }

    /** Thread-safe read */
    public synchronized <T> T read(Function<Database, T> operation) {
        return operation.apply(database);
    }

    /** Thread-safe update + Instant file persistence, then observers are notified */
    public <T> T update(Function<Database, T> operation) {
        T result;
        synchronized (this) {
            result = operation.apply(database);
            if (inTransaction) return result;
            try {
                save(database);
            } catch (RuntimeException failure) {
                database = load();
                throw failure;
            }
        }
        notifyObservers();
        return result;
    }

    // --- Observer pattern (subject side) ---
    public void registerObserver(DatabaseObserver o) { observers.add(o); }

    public void removeObserver(DatabaseObserver o) { observers.remove(o); }

    public void notifyObservers() {
        for (DatabaseObserver o : new ArrayList<>(observers)) o.databaseChanged();
    }
}
