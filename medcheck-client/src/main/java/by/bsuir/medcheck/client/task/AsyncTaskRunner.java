
package by.bsuir.medcheck.client.task;

import javafx.application.Platform;
import javafx.concurrent.Task;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class AsyncTaskRunner implements AutoCloseable {

    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "medcheck-ui-worker");
        t.setDaemon(true);
        return t;
    });

    private final Consumer<Boolean> busyListener;
    private final Consumer<String> statusListener;

    public AsyncTaskRunner(Consumer<Boolean> busyListener, Consumer<String> statusListener) {
        this.busyListener = Objects.requireNonNull(busyListener);
        this.statusListener = Objects.requireNonNull(statusListener);
    }

    public <T> void run(
            String statusMessage,
            Callable<T> backgroundWork,
            Consumer<T> onSuccess,
            Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return backgroundWork.call();
            }
        };

        task.setOnRunning(event -> {
            busyListener.accept(true);
            statusListener.accept(statusMessage);
        });

        task.setOnSucceeded(event -> {
            busyListener.accept(false);
            statusListener.accept("Готово");
            if (onSuccess != null) {
                onSuccess.accept(task.getValue());
            }
        });

        task.setOnFailed(event -> {
            busyListener.accept(false);
            Throwable error = task.getException();
            statusListener.accept("Ошибка выполнения операции");
            if (onError != null) {
                onError.accept(error);
            }
        });

        if (Platform.isFxApplicationThread()) {
            executor.submit(task);
        } else {
            Platform.runLater(() -> executor.submit(task));
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}