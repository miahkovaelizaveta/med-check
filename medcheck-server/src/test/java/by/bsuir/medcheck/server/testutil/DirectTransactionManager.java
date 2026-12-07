package by.bsuir.medcheck.server.testutil;

import by.bsuir.medcheck.server.persistence.TransactionManager;

import java.util.function.Supplier;

public class DirectTransactionManager implements TransactionManager {

    @Override
    public <T> T inTransaction(Supplier<T> action) {
        return action.get();
    }

    @Override
    public void inTransaction(Runnable action) {
        action.run();
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> action) {
        return action.get();
    }
}