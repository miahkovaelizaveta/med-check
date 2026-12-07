
package by.bsuir.medcheck.client;

import by.bsuir.medcheck.client.config.ClientConfig;
import by.bsuir.medcheck.client.network.ConnectionState;
import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.client.ui.AuthPane;
import by.bsuir.medcheck.client.ui.ClientSessionModel;
import by.bsuir.medcheck.client.ui.MainShellPane;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class MedCheckClientApp extends Application {

    private MedCheckTcpClient tcpClient;
    private AsyncTaskRunner taskRunner;
    private final ClientSessionModel sessionModel = new ClientSessionModel();

    private final ProgressIndicator progressIndicator = new ProgressIndicator();
    private final Label statusLabel = new Label("Готово");
    private final Label connectionBadge = new Label();

    private StackPane rootContent;
    private AuthPane authPane;
    private MainShellPane mainShellPane;

    @Override
    public void start(Stage primaryStage) {
        ClientConfig config = ClientConfig.load();
        this.tcpClient = new MedCheckTcpClient(config);
        this.taskRunner = new AsyncTaskRunner(this::setBusy, statusLabel::setText);

        tcpClient.addConnectionStateListener(state ->
                Platform.runLater(() -> updateConnectionBadge(state)));

        this.rootContent = new StackPane();
        this.authPane = new AuthPane(tcpClient, taskRunner, authResp -> {
            sessionModel.setCurrentUser(authResp.profile());
            showMainShell();
        });
        this.mainShellPane = new MainShellPane(tcpClient, taskRunner, sessionModel, this::handleLogout);

        BorderPane outerRoot = new BorderPane();
        outerRoot.setCenter(rootContent);
        outerRoot.setBottom(createStatusBar());

        showAuthScreen();

        Scene scene = new Scene(outerRoot, 1120, 740);
        var cssUrl = getClass().getResource("/styles.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        primaryStage.setTitle("MedCheck — Анализ лекарственных взаимодействий");
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(640);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private HBox createStatusBar() {
        progressIndicator.setPrefSize(16, 16);
        progressIndicator.setVisible(false);
        progressIndicator.setManaged(false);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(10, progressIndicator, statusLabel, spacer, connectionBadge);
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    private void setBusy(boolean busy) {
        progressIndicator.setVisible(busy);
        progressIndicator.setManaged(busy);
    }

    private void updateConnectionBadge(ConnectionState state) {
        connectionBadge.setText(state.getTitle());
        connectionBadge.getStyleClass().removeAll("badge-connected", "badge-reconnecting", "badge-disconnected");
        switch (state) {
            case CONNECTED -> connectionBadge.getStyleClass().add("badge-connected");
            case RECONNECTING -> connectionBadge.getStyleClass().add("badge-reconnecting");
            case DISCONNECTED -> connectionBadge.getStyleClass().add("badge-disconnected");
        }
    }

    private void showAuthScreen() {
        rootContent.getChildren().setAll(authPane);
    }

    private void showMainShell() {
        rootContent.getChildren().setAll(mainShellPane);
        mainShellPane.onSessionStarted();
    }

    private void handleLogout() {
        tcpClient.setAuthToken(null);
        sessionModel.clear();
        showAuthScreen();
    }

    @Override
    public void stop() {
        if (taskRunner != null) {
            taskRunner.close();
        }
        if (tcpClient != null) {
            tcpClient.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}