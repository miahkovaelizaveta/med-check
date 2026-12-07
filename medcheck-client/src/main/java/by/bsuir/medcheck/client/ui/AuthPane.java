package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.AuthResponse;
import by.bsuir.medcheck.common.dto.LoginRequest;
import by.bsuir.medcheck.common.dto.RegisterRequest;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class AuthPane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final Consumer<AuthResponse> onAuthenticated;

    public AuthPane(
            MedCheckTcpClient client,
            AsyncTaskRunner taskRunner,
            Consumer<AuthResponse> onAuthenticated) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.onAuthenticated = onAuthenticated;

        setAlignment(Pos.CENTER);
        setPadding(new Insets(28));
        setSpacing(14);

        Label brandTitle = new Label("MedCheck");
        brandTitle.getStyleClass().add("brand-hero");

        Label subtitle = new Label("Информационная система анализа лекарственных взаимодействий по МНН");
        subtitle.getStyleClass().add("secondary-text");
        subtitle.setWrapText(true);

        VBox headerBox = new VBox(4, brandTitle, subtitle);
        headerBox.setAlignment(Pos.CENTER);

        VBox authCard = new VBox(12);
        authCard.getStyleClass().add("card");
        authCard.setMaxWidth(460);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(createLoginTab(), createRegisterTab());
        authCard.getChildren().add(tabs);

        VBox serverCard = createServerConnectionBox();
        serverCard.getStyleClass().add("card");
        serverCard.setMaxWidth(460);

        getChildren().addAll(headerBox, authCard, serverCard);
    }

    private Tab createLoginTab() {
        GridPane grid = createFormGrid();

        TextField loginField = new TextField();
        loginField.setPromptText("Логин (например, demo или admin)");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Пароль");

        Button loginBtn = new Button("Войти в систему");
        loginBtn.getStyleClass().add("primary-button");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setDefaultButton(true);

        loginBtn.setOnAction(e -> {
            String login = loginField.getText().trim();
            String password = passwordField.getText();
            if (login.isEmpty() || password.isEmpty()) {
                UiAlerts.showWarning("Проверка ввода", "Введите логин и пароль.");
                return;
            }
            taskRunner.run(
                    "Выполняется вход...",
                    () -> client.login(new LoginRequest(login, password)),
                    onAuthenticated,
                    err -> UiAlerts.showError("Ошибка входа", err, null)
            );
        });

        grid.add(new Label("Логин:"), 0, 0);
        grid.add(loginField, 1, 0);
        grid.add(new Label("Пароль:"), 0, 1);
        grid.add(passwordField, 1, 1);
        grid.add(loginBtn, 1, 2);

        Label hint = new Label("Тестовые учётные записи: demo / demo123 (USER), admin / admin123 (ADMIN)");
        hint.getStyleClass().add("secondary-text");
        hint.setWrapText(true);
        grid.add(hint, 0, 3, 2, 1);

        return new Tab("Вход", grid);
    }

    private Tab createRegisterTab() {
        GridPane grid = createFormGrid();

        TextField loginField = new TextField();
        loginField.setPromptText("От 3 до 100 символов");
        TextField displayNameField = new TextField();
        displayNameField.setPromptText("Отображаемое имя");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Минимум 6 символов");
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Повторите пароль");

        Button regBtn = new Button("Создать учётную запись");
        regBtn.getStyleClass().add("primary-button");
        regBtn.setMaxWidth(Double.MAX_VALUE);

        regBtn.setOnAction(e -> {
            String login = loginField.getText().trim();
            String name = displayNameField.getText().trim();
            String pass = passwordField.getText();
            String confirm = confirmField.getText();
            if (login.length() < 3 || name.length() < 2 || pass.length() < 6) {
                UiAlerts.showWarning("Проверка ввода", "Заполните поля корректно (логин >= 3, имя >= 2, пароль >= 6 символов).");
                return;
            }
            if (!pass.equals(confirm)) {
                UiAlerts.showWarning("Проверка ввода", "Пароли не совпадают.");
                return;
            }
            taskRunner.run(
                    "Регистрация учётной записи...",
                    () -> client.register(new RegisterRequest(login, pass, name)),
                    onAuthenticated,
                    err -> UiAlerts.showError("Ошибка регистрации", err, null)
            );
        });

        grid.add(new Label("Логин:"), 0, 0);
        grid.add(loginField, 1, 0);
        grid.add(new Label("Имя:"), 0, 1);
        grid.add(displayNameField, 1, 1);
        grid.add(new Label("Пароль:"), 0, 2);
        grid.add(passwordField, 1, 2);
        grid.add(new Label("Повтор пароля:"), 0, 3);
        grid.add(confirmField, 1, 3);
        grid.add(regBtn, 1, 4);

        return new Tab("Регистрация", grid);
    }

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(16, 4, 8, 4));

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(115);
        ColumnConstraints inputCol = new ColumnConstraints();
        inputCol.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labelCol, inputCol);
        return grid;
    }

    private VBox createServerConnectionBox() {
        Label connTitle = new Label("Параметры подключения к серверу");
        connTitle.getStyleClass().add("secondary-text");

        TextField hostField = new TextField(client.getConfig().getHost());
        HBox.setHgrow(hostField, Priority.ALWAYS);
        TextField portField = new TextField(String.valueOf(client.getConfig().getPort()));
        portField.setPrefWidth(76);
        Button pingBtn = new Button("Проверить связь");

        pingBtn.setOnAction(e -> {
            try {
                String host = hostField.getText().trim();
                int port = Integer.parseInt(portField.getText().trim());
                client.updateEndpoint(host, port);
                taskRunner.run(
                        "Проверка соединения с сервером...",
                        client::ping,
                        ping -> UiAlerts.showInfo("Связь с сервером",
                                "Соединение установлено.\nВерсия справочника: " + ping.catalogVersion()),
                        err -> UiAlerts.showError("Нет связи с сервером", err, null)
                );
            } catch (NumberFormatException ex) {
                UiAlerts.showWarning("Ошибка порта", "Порт должен быть целым числом от 1 до 65535.");
            }
        });

        HBox row = new HBox(8, new Label("Адрес:"), hostField, new Label(":"), portField, pingBtn);
        row.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(8, connTitle, row);
        box.setPadding(new Insets(12, 16, 12, 16));
        return box;
    }
}