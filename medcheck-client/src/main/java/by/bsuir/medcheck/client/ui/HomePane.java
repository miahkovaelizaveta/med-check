
package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.CheckSummaryDto;
import by.bsuir.medcheck.common.dto.UserMedicationDto;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;

public class HomePane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final ClientSessionModel session;
    private final Runnable onSessionExpired;

    private final Label welcomeLabel = new Label();
    private final Label medsCountLabel = new Label("Загрузка...");
    private final Label checksCountLabel = new Label("Загрузка...");

    public HomePane(
            MedCheckTcpClient client,
            AsyncTaskRunner taskRunner,
            ClientSessionModel session,
            Consumer<String> navigator,
            Runnable onSessionExpired) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.session = session;
        this.onSessionExpired = onSessionExpired;

        setPadding(new Insets(20));
        setSpacing(16);

        Label title = new Label("Главная панель");
        title.getStyleClass().add("page-title");

        welcomeLabel.getStyleClass().add("section-title");

        Label disclaimer = new Label(
                "Важно: MedCheck предназначен только для предварительного информационного анализа "
                        + "потенциальных взаимодействий по действующим веществам (МНН). "
                        + "Система не ставит диагнозы, не подбирает лечение и не заменяет консультацию врача."
        );
        disclaimer.setWrapText(true);
        disclaimer.getStyleClass().add("disclaimer-banner");

        HBox cardsRow = new HBox(16);
        VBox medsCard = createStatCard("Мои принимаемые препараты", medsCountLabel,
                "Управление текущим списком лекарств", "Открыть список", () -> navigator.accept("MEDICATIONS"));
        VBox checkCard = createStatCard("Проверка нового препарата", checksCountLabel,
                "Проверка ровно одного нового средства относительно списка", "Начать проверку", () -> navigator.accept("CHECK"));
        VBox historyCard = createStatCard("Каталог и история", new Label("Справочник препаратов и архив снимков"),
                "Поиск по торговому названию и МНН", "Перейти в каталог", () -> navigator.accept("CATALOG"));

        cardsRow.getChildren().addAll(medsCard, checkCard, historyCard);

        getChildren().addAll(title, welcomeLabel, disclaimer, cardsRow);
    }

    private VBox createStatCard(
            String heading,
            Label metricLabel,
            String desc,
            String buttonText,
            Runnable action) {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");
        card.setPrefWidth(270);

        Label h = new Label(heading);
        h.getStyleClass().add("section-title");
        metricLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2563eb;");
        Label d = new Label(desc);
        d.setWrapText(true);

        Button btn = new Button(buttonText);
        btn.getStyleClass().add("primary-button");
        btn.setOnAction(e -> action.run());

        card.getChildren().addAll(h, metricLabel, d, btn);
        return card;
    }

    public void refresh() {
        if (session.getCurrentUser() != null) {
            welcomeLabel.setText("Добро пожаловать, " + session.getCurrentUser().displayName()
                    + " (" + session.getCurrentUser().role() + ")");
        }
        taskRunner.run(
                "Обновление сводки...",
                () -> {
                    List<UserMedicationDto> meds = client.getUserMedications();
                    List<CheckSummaryDto> checks = client.getCheckHistory();
                    return new int[]{meds.size(), checks.size()};
                },
                counts -> {
                    medsCountLabel.setText("Препаратов в списке: " + counts[0]);
                    checksCountLabel.setText("Выполнено проверок: " + counts[1]);
                },
                err -> UiAlerts.showError("Ошибка загрузки сводки", err, onSessionExpired)
        );
    }
}