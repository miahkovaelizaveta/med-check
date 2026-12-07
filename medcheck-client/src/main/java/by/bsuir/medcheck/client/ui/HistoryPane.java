package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.CheckSummaryDto;
import by.bsuir.medcheck.common.model.SeverityLevel;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class HistoryPane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final ClientSessionModel session;
    private final Consumer<CheckReportDto> onOpenReport;
    private final Runnable onSessionExpired;

    private final ObservableList<CheckSummaryDto> history = FXCollections.observableArrayList();
    private final TableView<CheckSummaryDto> table = new TableView<>(history);

    public HistoryPane(
            MedCheckTcpClient client,
            AsyncTaskRunner taskRunner,
            ClientSessionModel session,
            Consumer<CheckReportDto> onOpenReport,
            Runnable onSessionExpired) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.session = session;
        this.onOpenReport = onOpenReport;
        this.onSessionExpired = onSessionExpired;

        setPadding(new Insets(20));
        setSpacing(14);

        Label title = new Label("История проверок");
        title.getStyleClass().add("page-title");

        Button openBtn = new Button("Открыть сохранённый отчёт");
        openBtn.getStyleClass().add("primary-button");
        openBtn.setOnAction(e -> openSelected());

        Button refreshBtn = new Button("Обновить список");
        refreshBtn.setOnAction(e -> refresh());

        HBox toolbar = new HBox(10, openBtn, refreshBtn);

        configureTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox tableCard = new VBox(10, toolbar, table);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        getChildren().addAll(title, tableCard);
    }

    private void configureTable() {
        TableColumn<CheckSummaryDto, String> dateCol = new TableColumn<>("Дата проверки");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(UiAlerts.formatInstant(c.getValue().checkedAt())));
        dateCol.setPrefWidth(145);

        TableColumn<CheckSummaryDto, String> drugCol = new TableColumn<>("Проверяемый препарат");
        drugCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().newDrugName()));
        drugCol.setPrefWidth(270);

        TableColumn<CheckSummaryDto, SeverityLevel> riskCol = new TableColumn<>("Макс. риск");
        riskCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().highestSeverity()));
        riskCol.setPrefWidth(165);
        riskCol.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(SeverityLevel severity, boolean empty) {
                super.updateItem(severity, empty);
                if (empty) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.getStyleClass().setAll("risk-badge");
                if (severity == null) {
                    badge.setText("Не найдено");
                    badge.getStyleClass().add("risk-none");
                } else {
                    badge.setText(severity.name());
                    switch (severity) {
                        case CONTRAINDICATED, MAJOR -> badge.getStyleClass().add("risk-high");
                        case MODERATE -> badge.getStyleClass().add("risk-moderate");
                        case MINOR -> badge.getStyleClass().add("risk-low");
                    }
                }
                setGraphic(badge);
                setText(null);
            }
        });

        TableColumn<CheckSummaryDto, String> dupCol = new TableColumn<>("Дубли МНН");
        dupCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().hasDuplicates() ? "Да" : "Нет"));
        dupCol.setPrefWidth(95);

        TableColumn<CheckSummaryDto, String> cntCol = new TableColumn<>("Предупреждений");
        cntCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().findingsCount())));
        cntCol.setPrefWidth(120);

        TableColumn<CheckSummaryDto, String> verCol = new TableColumn<>("Версия справочника");
        verCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().catalogVersion()));
        verCol.setPrefWidth(135);

        table.getColumns().addAll(dateCol, drugCol, riskCol, dupCol, cntCol, verCol);
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                openSelected();
            }
        });
    }

    public void refresh() {
        taskRunner.run(
                "Загрузка истории проверок...",
                client::getCheckHistory,
                history::setAll,
                err -> UiAlerts.showError("Ошибка загрузки истории", err, onSessionExpired)
        );
    }

    private void openSelected() {
        CheckSummaryDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiAlerts.showWarning("Выбор", "Выберите проверку из таблицы.");
            return;
        }
        taskRunner.run(
                "Загрузка снимка проверки...",
                () -> client.getCheckDetails(selected.checkId()),
                report -> {
                    session.setLastReport(report);
                    onOpenReport.accept(report);
                },
                err -> UiAlerts.showError("Ошибка загрузки проверки", err, onSessionExpired)
        );
    }
}