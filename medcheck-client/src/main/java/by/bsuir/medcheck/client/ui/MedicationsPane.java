
package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.AddUserMedicationRequest;
import by.bsuir.medcheck.common.dto.DrugDto;
import by.bsuir.medcheck.common.dto.DrugSubstanceDto;
import by.bsuir.medcheck.common.dto.UserMedicationDto;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.stream.Collectors;

public class MedicationsPane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final Runnable onSessionExpired;

    private final ObservableList<UserMedicationDto> items = FXCollections.observableArrayList();
    private final TableView<UserMedicationDto> table = new TableView<>(items);
    private final Label detailsLabel = new Label("Выберите препарат в таблице для просмотра состава МНН.");

    public MedicationsPane(MedCheckTcpClient client, AsyncTaskRunner taskRunner, Runnable onSessionExpired) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.onSessionExpired = onSessionExpired;

        setPadding(new Insets(20));
        setSpacing(12);

        Label title = new Label("Мои принимаемые препараты");
        title.getStyleClass().add("page-title");

        Button addBtn = new Button("Добавить препарат из каталога");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setOnAction(e -> openAddDialog());

        Button removeBtn = new Button("Удалить из списка");
        removeBtn.getStyleClass().add("danger-button");
        removeBtn.setOnAction(e -> removeSelected());

        Button refreshBtn = new Button("Обновить");
        refreshBtn.setOnAction(e -> refresh());

        HBox toolbar = new HBox(10, addBtn, removeBtn, refreshBtn);

        configureTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox detailsCard = new VBox(6, new Label("Состав выбранного препарата:"), detailsLabel);
        detailsCard.getStyleClass().add("card");
        detailsLabel.setWrapText(true);

        getChildren().addAll(title, toolbar, table, detailsCard);
    }

    private void configureTable() {
        TableColumn<UserMedicationDto, String> brandCol = new TableColumn<>("Торговое название");
        brandCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().drug().brandName()));
        brandCol.setPrefWidth(200);

        TableColumn<UserMedicationDto, String> formCol = new TableColumn<>("Форма / дозировка");
        formCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().drug().dosageForm() + ", " + c.getValue().drug().strength()));
        formCol.setPrefWidth(190);

        TableColumn<UserMedicationDto, String> innCol = new TableColumn<>("Действующие вещества (МНН)");
        innCol.setCellValueFactory(c -> new SimpleStringProperty(formatSubstances(c.getValue().drug())));
        innCol.setPrefWidth(260);

        TableColumn<UserMedicationDto, String> userDoseCol = new TableColumn<>("Личная заметка о дозировке");
        userDoseCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().dosageText() != null ? c.getValue().dosageText() : "-"));
        userDoseCol.setPrefWidth(170);

        TableColumn<UserMedicationDto, String> addedCol = new TableColumn<>("Добавлен");
        addedCol.setCellValueFactory(c -> new SimpleStringProperty(UiAlerts.formatInstant(c.getValue().addedAt())));
        addedCol.setPrefWidth(130);

        table.getColumns().addAll(brandCol, formCol, innCol, userDoseCol, addedCol);
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected == null) {
                detailsLabel.setText("Выберите препарат в таблице для просмотра состава МНН.");
            } else {
                DrugDto d = selected.drug();
                String comment = selected.instructionsText() != null ? "\nЗаметка: " + selected.instructionsText() : "";
                detailsLabel.setText(d.brandName() + " (" + d.dosageForm() + ", " + d.strength() + ")\n"
                        + "МНН: " + formatSubstances(d) + comment);
            }
        });
    }

    public void refresh() {
        taskRunner.run(
                "Загрузка списка препаратов...",
                client::getUserMedications,
                items::setAll,
                err -> UiAlerts.showError("Ошибка загрузки списка", err, onSessionExpired)
        );
    }

    private void removeSelected() {
        UserMedicationDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiAlerts.showWarning("Выбор", "Выберите препарат для удаления из списка.");
            return;
        }
        boolean confirmed = UiAlerts.confirm(
                "Удаление из списка",
                "Исключить '" + selected.drug().brandName()
                        + "' из текущего списка? История прошлых проверок будет сохранена."
        );
        if (!confirmed) {
            return;
        }
        taskRunner.run(
                "Удаление препарата...",
                () -> {
                    client.removeUserMedication(selected.id());
                    return client.getUserMedications();
                },
                items::setAll,
                err -> UiAlerts.showError("Ошибка удаления", err, onSessionExpired)
        );
    }

    private void openAddDialog() {
        Dialog<AddUserMedicationRequest> dialog = new Dialog<>();
        dialog.setTitle("Добавить препарат в мой список");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField searchField = new TextField();
        searchField.setPromptText("Поиск по торговому названию или МНН");
        Button searchBtn = new Button("Найти");

        ObservableList<DrugDto> searchResults = FXCollections.observableArrayList();
        ListView<DrugDto> listView = new ListView<>(searchResults);
        listView.setPrefHeight(180);
        listView.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(DrugDto item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.brandName() + " (" + item.dosageForm() + ", " + item.strength()
                            + ") — МНН: " + formatSubstances(item));
                }
            }
        });

        TextField dosageField = new TextField();
        dosageField.setPromptText("Например: 1 таб. 1 раз в день (необязательно)");
        TextField noteField = new TextField();
        noteField.setPromptText("Примечание (необязательно)");

        Runnable doSearch = () -> taskRunner.run(
                "Поиск препаратов...",
                () -> client.searchDrugs(searchField.getText()),
                searchResults::setAll,
                err -> UiAlerts.showError("Ошибка поиска", err, onSessionExpired)
        );
        searchBtn.setOnAction(e -> doSearch.run());
        doSearch.run();

        GridPane content = new GridPane();
        content.setHgap(10);
        content.setVgap(10);
        content.setPrefWidth(520);
        content.add(new HBox(8, searchField, searchBtn), 0, 0, 2, 1);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        content.add(listView, 0, 1, 2, 1);
        content.add(new Label("Дозировка:"), 0, 2);
        content.add(dosageField, 1, 2);
        content.add(new Label("Примечание:"), 0, 3);
        content.add(noteField, 1, 3);

        dialog.getDialogPane().setContent(content);
        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK && listView.getSelectionModel().getSelectedItem() != null) {
                return new AddUserMedicationRequest(
                        listView.getSelectionModel().getSelectedItem().id(),
                        dosageField.getText(),
                        noteField.getText()
                );
            }
            return null;
        });

        dialog.showAndWait().ifPresent(req -> taskRunner.run(
                "Добавление препарата...",
                () -> {
                    client.addUserMedication(req);
                    return client.getUserMedications();
                },
                items::setAll,
                err -> UiAlerts.showError("Не удалось добавить препарат", err, onSessionExpired)
        ));
    }

    public static String formatSubstances(DrugDto drug) {
        List<DrugSubstanceDto> subs = drug.substances();
        if (subs == null || subs.isEmpty()) {
            return "Не указаны в справочнике";
        }
        return subs.stream()
                .map(s -> s.amount() != null
                        ? s.innName() + " (" + s.amount() + " " + (s.unit() != null ? s.unit() : "") + ")"
                        : s.innName())
                .collect(Collectors.joining(", "));
    }
}