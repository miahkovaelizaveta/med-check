
package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.ChangePasswordRequest;
import by.bsuir.medcheck.common.dto.UpdateProfileRequest;
import by.bsuir.medcheck.common.dto.UserProfileDto;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class ProfilePane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final ClientSessionModel session;
    private final Consumer<UserProfileDto> onProfileUpdated;
    private final Runnable onSessionExpired;

    private final Label loginValue = new Label();
    private final Label roleValue = new Label();
    private final Label createdAtValue = new Label();
    private final TextField displayNameField = new TextField();

    public ProfilePane(
            MedCheckTcpClient client,
            AsyncTaskRunner taskRunner,
            ClientSessionModel session,
            Consumer<UserProfileDto> onProfileUpdated,
            Runnable onSessionExpired) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.session = session;
        this.onProfileUpdated = onProfileUpdated;
        this.onSessionExpired = onSessionExpired;

        setPadding(new Insets(20));
        setSpacing(16);

        Label title = new Label("Профиль пользователя");
        title.getStyleClass().add("page-title");

        VBox profileCard = new VBox(12);
        profileCard.getStyleClass().add("card");
        profileCard.setMaxWidth(520);

        GridPane profileGrid = new GridPane();
        profileGrid.setHgap(12);
        profileGrid.setVgap(10);
        profileGrid.add(new Label("Логин (неизменяемый):"), 0, 0);
        profileGrid.add(loginValue, 1, 0);
        profileGrid.add(new Label("Роль:"), 0, 1);
        profileGrid.add(roleValue, 1, 1);
        profileGrid.add(new Label("Дата регистрации:"), 0, 2);
        profileGrid.add(createdAtValue, 1, 2);
        profileGrid.add(new Label("Отображаемое имя:"), 0, 3);
        profileGrid.add(displayNameField, 1, 3);

        Button saveProfileBtn = new Button("Сохранить имя");
        saveProfileBtn.getStyleClass().add("primary-button");
        saveProfileBtn.setOnAction(e -> {
            String name = displayNameField.getText().trim();
            if (name.length() < 2) {
                UiAlerts.showWarning("Проверка ввода", "Имя должно содержать минимум 2 символа.");
                return;
            }
            taskRunner.run(
                    "Сохранение профиля...",
                    () -> client.updateProfile(new UpdateProfileRequest(name)),
                    updated -> {
                        session.setCurrentUser(updated);
                        onProfileUpdated.accept(updated);
                        fillProfile(updated);
                        UiAlerts.showInfo("Профиль", "Отображаемое имя обновлено.");
                    },
                    err -> UiAlerts.showError("Ошибка обновления профиля", err, onSessionExpired)
            );
        });
        profileCard.getChildren().addAll(new Label("Основные данные"), profileGrid, saveProfileBtn);

        VBox passwordCard = new VBox(12);
        passwordCard.getStyleClass().add("card");
        passwordCard.setMaxWidth(520);

        PasswordField currentPass = new PasswordField();
        PasswordField newPass = new PasswordField();
        PasswordField confirmPass = new PasswordField();

        GridPane passGrid = new GridPane();
        passGrid.setHgap(12);
        passGrid.setVgap(10);
        passGrid.add(new Label("Текущий пароль:"), 0, 0);
        passGrid.add(currentPass, 1, 0);
        passGrid.add(new Label("Новый пароль:"), 0, 1);
        passGrid.add(newPass, 1, 1);
        passGrid.add(new Label("Повтор нового пароля:"), 0, 2);
        passGrid.add(confirmPass, 1, 2);

        Button changePassBtn = new Button("Сменить пароль");
        changePassBtn.getStyleClass().add("primary-button");
        changePassBtn.setOnAction(e -> {
            if (!newPass.getText().equals(confirmPass.getText())) {
                UiAlerts.showWarning("Проверка ввода", "Новые пароли не совпадают.");
                return;
            }
            if (newPass.getText().length() < 6) {
                UiAlerts.showWarning("Проверка ввода", "Новый пароль должен быть не короче 6 символов.");
                return;
            }
            taskRunner.run(
                    "Смена пароля...",
                    () -> {
                        client.changePassword(new ChangePasswordRequest(currentPass.getText(), newPass.getText()));
                        return null;
                    },
                    v -> {
                        currentPass.clear();
                        newPass.clear();
                        confirmPass.clear();
                        UiAlerts.showInfo("Пароль", "Пароль успешно изменён.");
                    },
                    err -> UiAlerts.showError("Ошибка смены пароля", err, onSessionExpired)
            );
        });
        passwordCard.getChildren().addAll(new Label("Безопасность"), passGrid, changePassBtn);

        getChildren().addAll(title, profileCard, passwordCard);
    }

    public void refresh() {
        taskRunner.run(
                "Загрузка профиля...",
                client::getProfile,
                profile -> {
                    session.setCurrentUser(profile);
                    fillProfile(profile);
                },
                err -> UiAlerts.showError("Ошибка загрузки профиля", err, onSessionExpired)
        );
    }

    private void fillProfile(UserProfileDto p) {
        loginValue.setText(p.login());
        roleValue.setText(p.role().name());
        createdAtValue.setText(UiAlerts.formatInstant(p.createdAt()));
        displayNameField.setText(p.displayName());
    }
}