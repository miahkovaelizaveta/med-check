
package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.AddUserMedicationRequest;
import by.bsuir.medcheck.common.dto.DrugDto;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class CatalogPane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final ClientSessionModel session;
    private final Consumer<String> navigator;
    private final Runnable onSessionExpired;

    private final TextField searchField = new TextField();
    private final ObservableList<DrugDto> drugs = FXCollections.observableArrayList();
    private final TableView<DrugDto> table = new TableView<>(drugs);
    private final Label cardDetails = new Label("Выберите препарат в каталоге, чтобы просмотреть карточку и действующие вещества (МНН).");

    public CatalogPane(
            MedCheckTcpClient client,
            AsyncTaskRunner taskRunner,
            ClientSessionModel session,
            Consumer<String> navigator,
            Runnable onSessionExpired) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.session = session;
        this.navigator = navigator;
        this.onSessionExpired = onSessionExpired;

        setPadding(new Insets(20));
        setSpacing(12);

        Label title = new Label("Каталог лекарственных препаратов");
        title.getStyleClass().add("page-title");

        searchField.setPromptText("Введите торговое название или МНН...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> refresh());

        Button searchBtn = new Button("Найти");
        searchBtn.getStyleClass().add("primary-button");
        searchBtn.setOnAction(e -> refresh());

        HBox searchRow = new HBox(10, searchField, searchBtn);

        configureTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        Button addToListBtn = new Button("Добавить в «Мои препараты»");
        addToListBtn.setOnAction(e -> addSelectedToMyList());

        Button sendToCheckBtn = new Button("Проверить этот препарат");
        sendToCheckBtn.getStyleClass().add("primary-button");
        sendToCheckBtn.setOnAction(e -> sendSelectedToCheck());

        cardDetails.setWrapText(true);
        VBox detailsBox = new VBox(10, new Label("Карточка препарата:"), cardDetails, new HBox(10, addToListBtn, sendToCheckBtn));
        detailsBox.getStyleClass().add("card");

        getChildren().addAll(title, searchRow, table, detailsBox);
    }

    private void configureTable() {
        TableColumn<DrugDto, String> brandCol = new TableColumn<>("Торговое название");
        brandCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().brandName()));
        brandCol.setPrefWidth(210);

        TableColumn<DrugDto, String> formCol = new TableColumn<>("Форма выпуска");
        formCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().dosageForm()));
        formCol.setPrefWidth(180);

        TableColumn<DrugDto, String> strengthCol = new TableColumn<>("Дозировка");
        strengthCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().strength()));
        strengthCol.setPrefWidth(140);

        TableColumn<DrugDto, String> innCol = new TableColumn<>("Действующие вещества (МНН)");
        innCol.setCellValueFactory(c -> new SimpleStringProperty(MedicationsPane.formatSubstances(c.getValue())));
        innCol.setPrefWidth(320);

        table.getColumns().addAll(brandCol, formCol, strengthCol, innCol);
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected == null) {
                cardDetails.setText("Выберите препарат в каталоге, чтобы просмотреть карточку и действующие вещества (МНН).");
            } else {
                String desc = selected.description() != null ? selected.description() : "Описание отсутствует";
                cardDetails.setText(selected.brandName() + " — " + selected.dosageForm() + ", " + selected.strength()
                        + "\nДействующие вещества (МНН): " + MedicationsPane.formatSubstances(selected)
                        + "\nОписание: " + desc);
            }
        });
    }

    public void refresh() {
        String query = searchField.getText().trim();
        taskRunner.run(
                "Поиск в каталоге...",
                () -> client.searchDrugs(query),
                drugs::setAll,
                err -> UiAlerts.showError("Ошибка поиска", err, onSessionExpired)
        );
    }

    private void addSelectedToMyList() {
        DrugDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiAlerts.showWarning("Выбор", "Выберите препарат в каталоге.");
            return;
        }
        taskRunner.run(
                "Добавление препарата в список...",
                () -> client.addUserMedication(new AddUserMedicationRequest(selected.id(), null, null)),
                added -> UiAlerts.showInfo("Готово", "Препарат '" + selected.brandName() + "' добавлен в «Мои препараты»."),
                err -> UiAlerts.showError("Не удалось добавить препарат", err, onSessionExpired)
        );
    }

    private void sendSelectedToCheck() {
        DrugDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiAlerts.showWarning("Выбор", "Выберите препарат в каталоге.");
            return;
        }
        session.setPreselectedDrugForCheck(selected);
        navigator.accept("CHECK");
    }
}