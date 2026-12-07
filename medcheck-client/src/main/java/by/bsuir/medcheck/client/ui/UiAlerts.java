
package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.ServerRequestException;
import by.bsuir.medcheck.common.exception.ErrorCode;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.Optional;

public final class UiAlerts {

    public static final DateTimeFormatter DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    private UiAlerts() {
    }

    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showError(String title, Throwable error, Runnable onSessionExpired) {
        String message = error != null && error.getMessage() != null
                ? error.getMessage()
                : "Неизвестная ошибка";
        if (error instanceof ServerRequestException sre && sre.getErrorCode() == ErrorCode.AUTHENTICATION_FAILED) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Сессия завершена");
            alert.setHeaderText(null);
            alert.setContentText(message + "\nПожалуйста, выполните вход повторно.");
            alert.showAndWait();
            if (onSessionExpired != null) {
                onSessionExpired.run();
            }
            return;
        }
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static boolean confirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public static String formatInstant(TemporalAccessor instant) {
        return instant != null ? DATE_TIME_FMT.format(instant) : "-";
    }
}