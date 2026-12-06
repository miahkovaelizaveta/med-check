package by.bsuir.medcheck.server.persistence;

import java.util.function.Supplier;

public interface TransactionManager {

    <T> T inTransaction(Supplier<T> action);

    void inTransaction(Runnable action);

    <T> T inReadOnlyTransaction(Supplier<T> action);
}