package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.DrugDto;
import by.bsuir.medcheck.common.dto.UserMedicationDto;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class CheckPane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final ClientSessionModel session;
    private final Consumer<CheckReportDto> onCheckCompleted;
    private final Runnable onSessionExpired;

    private final TextField searchField = new TextField();
    private final ObservableList<DrugDto> catalogItems = FXCollections.observableArrayList();
    private final ListView<DrugDto> catalogList = new ListView<>(catalogItems);
    private final ObservableList<String> currentMedNames = FXCollections.observableArrayList();
    private final Label selectedLabel = new Label();

    public CheckPane(
            MedCheckTcpClient client,
            AsyncTaskRunner taskRunner,
            ClientSessionModel session,
            Consumer<CheckReportDto> onCheckCompleted,
            Runnable onSessionExpired) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.session = session;
        this.onCheckCompleted = onCheckCompleted;
        this.onSessionExpired = onSessionExpired;

        setPadding(new Insets(20));
        setSpacing(14);

        Label title = new Label("Проверка совместимости одного нового препарата");
        title.getStyleClass().add("page-title");

        Label info = new Label(
                "Выберите ровно один новый препарат из каталога. Сервер сопоставит его действующие вещества (МНН) "
                        + "с вашим текущим списком. Новый препарат не будет добавлен в список автоматически."
        );
        info.setWrapText(true);
        info.getStyleClass().add("disclaimer-banner");

        searchField.setPromptText("Поиск нового препарата по названию или МНН...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> loadCatalog());
        Button searchBtn = new Button("Найти");
        searchBtn.setOnAction(e -> loadCatalog());

        catalogList.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        catalogList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(DrugDto item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.brandName() + " (" + item.dosageForm() + ", " + item.strength()
                            + ") — МНН: " + MedicationsPane.formatSubstances(item));
                }
            }
        });
        catalogList.getSelectionModel().selectedItemProperty().addListener((obs, o, selected) ->
                updateSelectedBanner(selected));

        updateSelectedBanner(null);

        Label leftTitle = new Label("1. Выберите один новый препарат");
        leftTitle.getStyleClass().add("section-title");
        VBox leftCard = new VBox(10, leftTitle, new HBox(8, searchField, searchBtn), catalogList);
        leftCard.getStyleClass().add("card");
        VBox.setVgrow(catalogList, Priority.ALWAYS);
        HBox.setHgrow(leftCard, Priority.ALWAYS);

        ListView<String> currentMedsView = new ListView<>(currentMedNames);
        Label rightTitle = new Label("2. Ваш текущий список (справочно)");
        rightTitle.getStyleClass().add("section-title");
        Label rightHint = new Label("Сравнение выполняется сервером с этими препаратами:");
        rightHint.getStyleClass().add("secondary-text");
        rightHint.setWrapText(true);

        VBox rightCard = new VBox(10, rightTitle, rightHint, currentMedsView);
        rightCard.getStyleClass().add("card");
        rightCard.setPrefWidth(320);
        rightCard.setMinWidth(280);
        VBox.setVgrow(currentMedsView, Priority.ALWAYS);

        HBox split = new HBox(14, leftCard, rightCard);
        VBox.setVgrow(split, Priority.ALWAYS);

        Button runBtn = new Button("Запустить проверку совместимости");
        runBtn.getStyleClass().add("primary-button");
        runBtn.setStyle("-fx-font-size: 14px; -fx-padding: 8 22 8 22; -fx-min-height: 40; -fx-pref-height: 40;");
        runBtn.setOnAction(e -> runAnalysis());

        selectedLabel.setWrapText(true);
        selectedLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(selectedLabel, Priority.ALWAYS);

        HBox actionCard = new HBox(14, selectedLabel, runBtn);
        actionCard.getStyleClass().add("card");
        actionCard.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(title, info, split, actionCard);
    }

    private void updateSelectedBanner(DrugDto selected) {
        selectedLabel.getStyleClass().removeAll("selected-drug-box", "unselected-drug-box");
        if (selected == null) {
            selectedLabel.setText("Препарат не выбран — выберите ровно одно средство в списке слева для запуска проверки.");
            selectedLabel.getStyleClass().add("unselected-drug-box");
        } else {
            selectedLabel.setText("Выбран препарат: " + selected.brandName()
                    + " (" + selected.dosageForm() + ", " + selected.strength() + ")\n"
                    + "Действующие вещества (МНН): " + MedicationsPane.formatSubstances(selected));
            selectedLabel.getStyleClass().add("selected-drug-box");
        }
    }

    public void refresh() {
        loadCatalog();
        taskRunner.run(
                "Загрузка текущего списка...",
                client::getUserMedications,
                meds -> currentMedNames.setAll(meds.stream()
                        .map(this::formatCurrentMed)
                        .toList()),
                err -> UiAlerts.showError("Ошибка загрузки списка", err, onSessionExpired)
        );
    }

    private void loadCatalog() {
        taskRunner.run(
                "Поиск препаратов...",
                () -> client.searchDrugs(searchField.getText().trim()),
                list -> {
                    catalogItems.setAll(list);
                    DrugDto preselected = session.getPreselectedDrugForCheck();
                    if (preselected != null) {
                        list.stream()
                                .filter(d -> d.id().equals(preselected.id()))
                                .findFirst()
                                .ifPresent(d -> catalogList.getSelectionModel().select(d));
                        session.setPreselectedDrugForCheck(null);
                    }
                },
                err -> UiAlerts.showError("Ошибка поиска каталога", err, onSessionExpired)
        );
    }

    private void runAnalysis() {
        DrugDto selected = catalogList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiAlerts.showWarning("Выбор препарата", "Выберите ровно один новый препарат для проверки.");
            return;
        }
        taskRunner.run(
                "Сервер выполняет анализ взаимодействий...",
                () -> client.checkDrugInteraction(selected.id()),
                report -> {
                    session.setLastReport(report);
                    onCheckCompleted.accept(report);
                },
                err -> UiAlerts.showError("Проверка не выполнена", err, onSessionExpired)
        );
    }

    private String formatCurrentMed(UserMedicationDto um) {
        return um.drug().brandName() + " (" + MedicationsPane.formatSubstances(um.drug()) + ")";
    }
}