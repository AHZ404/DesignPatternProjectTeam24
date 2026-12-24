package database;

/** DESIGN PATTERN: Observer (Observer interface). Every screen implements it and registers with JsonRepository. */
public interface DatabaseObserver {
    /** Called after every change saved to the database, so the screen can refresh itself. */
    void databaseChanged();
}
