package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.UserProfileDto;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;

public class MainShellPane extends BorderPane {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final ClientSessionModel session;
    private final Runnable onLogout;

    private final Label userInfoLabel = new Label();
    private final StackPane centerContainer = new StackPane();
    private final Map<String, Button> navButtons = new LinkedHashMap<>();

    private final HomePane homePane;
    private final MedicationsPane medicationsPane;
    private final CatalogPane catalogPane;
    private final CheckPane checkPane;
    private final ResultPane resultPane;
    private final HistoryPane historyPane;
    private final ProfilePane profilePane;
    private final AdminPane adminPane;

    public MainShellPane(
            MedCheckTcpClient client,
            AsyncTaskRunner taskRunner,
            ClientSessionModel session,
            Runnable onLogout) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.session = session;
        this.onLogout = onLogout;

        this.homePane = new HomePane(client, taskRunner, session, this::navigateTo, onLogout);
        this.medicationsPane = new MedicationsPane(client, taskRunner, onLogout);
        this.catalogPane = new CatalogPane(client, taskRunner, session, this::navigateTo, onLogout);
        this.checkPane = new CheckPane(client, taskRunner, session, this::openCheckResult, onLogout);
        this.resultPane = new ResultPane(client, taskRunner, session, onLogout);
        this.historyPane = new HistoryPane(client, taskRunner, session, this::openCheckResult, onLogout);
        this.profilePane = new ProfilePane(client, taskRunner, session, this::updateHeaderUser, onLogout);
        this.adminPane = new AdminPane(client, taskRunner, onLogout);

        setTop(createTopBar());
        setLeft(createSideBar());
        setCenter(centerContainer);
    }

    private HBox createTopBar() {
        Label title = new Label("MedCheck");
        title.getStyleClass().add("topbar-title");

        Label subtitle = new Label("Анализ лекарственных взаимодействий");
        subtitle.getStyleClass().add("topbar-subtitle");

        VBox brandBox = new VBox(1, title, subtitle);

        userInfoLabel.getStyleClass().add("topbar-meta");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button logoutBtn = new Button("Выйти");
        logoutBtn.getStyleClass().add("topbar-logout-button");
        logoutBtn.setOnAction(e -> {
            taskRunner.run(
                    "Завершение сессии...",
                    () -> {
                        client.logout();
                        return null;
                    },
                    v -> onLogout.run(),
                    err -> onLogout.run()
            );
        });

        HBox topBar = new HBox(14, brandBox, spacer, userInfoLabel, logoutBtn);
        topBar.getStyleClass().add("topbar");
        return topBar;
    }

    private VBox createSideBar() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");

        Label mainSection = new Label("РАБОЧАЯ ОБЛАСТЬ");
        mainSection.getStyleClass().add("nav-section-label");
        sidebar.getChildren().add(mainSection);

        addNavButton(sidebar, "HOME", "▪  Главная");
        addNavButton(sidebar, "MEDICATIONS", "≡  Мои препараты");
        addNavButton(sidebar, "CATALOG", "◎  Каталог");
        addNavButton(sidebar, "CHECK", "✓  Проверка");
        addNavButton(sidebar, "RESULT", "◈  Результат");
        addNavButton(sidebar, "HISTORY", "◷  История");

        Separator sep = new Separator();
        sep.setPadding(new Insets(6, 0, 4, 0));
        sidebar.getChildren().add(sep);

        addNavButton(sidebar, "PROFILE", "●  Профиль");
        addNavButton(sidebar, "ADMIN", "⚙  Администрирование");

        return sidebar;
    }

    private void addNavButton(VBox sidebar, String key, String text) {
        Button btn = new Button(text);
        btn.getStyleClass().add("nav-button");
        btn.setOnAction(e -> navigateTo(key));
        navButtons.put(key, btn);
        sidebar.getChildren().add(btn);
    }

    public void onSessionStarted() {
        updateHeaderUser(session.getCurrentUser());
        Button adminBtn = navButtons.get("ADMIN");
        boolean isAdmin = session.isAdmin();
        adminBtn.setVisible(isAdmin);
        adminBtn.setManaged(isAdmin);
        navigateTo("HOME");
    }

    private void updateHeaderUser(UserProfileDto user) {
        if (user != null) {
            userInfoLabel.setText(user.displayName() + " · " + user.login() + " (" + user.role() + ")");
        } else {
            userInfoLabel.setText("");
        }
    }

    public void navigateTo(String screenKey) {
        navButtons.forEach((key, btn) -> {
            btn.getStyleClass().remove("nav-button-active");
            if (key.equals(screenKey)) {
                btn.getStyleClass().add("nav-button-active");
            }
        });

        switch (screenKey) {
            case "HOME" -> {
                centerContainer.getChildren().setAll(homePane);
                homePane.refresh();
            }
            case "MEDICATIONS" -> {
                centerContainer.getChildren().setAll(medicationsPane);
                medicationsPane.refresh();
            }
            case "CATALOG" -> {
                centerContainer.getChildren().setAll(catalogPane);
                catalogPane.refresh();
            }
            case "CHECK" -> {
                centerContainer.getChildren().setAll(checkPane);
                checkPane.refresh();
            }
            case "RESULT" -> {
                centerContainer.getChildren().setAll(resultPane);
                resultPane.displayReport(session.getLastReport());
            }
            case "HISTORY" -> {
                centerContainer.getChildren().setAll(historyPane);
                historyPane.refresh();
            }
            case "PROFILE" -> {
                centerContainer.getChildren().setAll(profilePane);
                profilePane.refresh();
            }
            case "ADMIN" -> {
                if (session.isAdmin()) {
                    centerContainer.getChildren().setAll(adminPane);
                    adminPane.refresh();
                }
            }
            default -> {
                centerContainer.getChildren().setAll(homePane);
                homePane.refresh();
            }
        }
        BorderPane.setMargin(centerContainer, new Insets(0));
    }

    private void openCheckResult(CheckReportDto report) {
        session.setLastReport(report);
        navigateTo("RESULT");
    }
}