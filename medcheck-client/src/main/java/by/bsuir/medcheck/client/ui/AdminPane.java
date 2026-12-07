
package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.AuditLogDto;
import by.bsuir.medcheck.common.dto.DrugDto;
import by.bsuir.medcheck.common.dto.DrugSubstanceDto;
import by.bsuir.medcheck.common.dto.DrugSubstanceInputDto;
import by.bsuir.medcheck.common.dto.InteractionRuleDto;
import by.bsuir.medcheck.common.dto.InteractionSourceDto;
import by.bsuir.medcheck.common.dto.SaveDrugRequest;
import by.bsuir.medcheck.common.dto.SaveInteractionRequest;
import by.bsuir.medcheck.common.dto.SaveSourceRequest;
import by.bsuir.medcheck.common.dto.SaveSubstanceRequest;
import by.bsuir.medcheck.common.dto.SubstanceDto;
import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.common.model.SeverityLevel;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class AdminPane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final Runnable onSessionExpired;

    private final ObservableList<SubstanceDto> substances = FXCollections.observableArrayList();
    private final ObservableList<DrugDto> drugs = FXCollections.observableArrayList();
    private final ObservableList<InteractionRuleDto> interactions = FXCollections.observableArrayList();
    private final ObservableList<InteractionSourceDto> sources = FXCollections.observableArrayList();
    private final ObservableList<AuditLogDto> auditLogs = FXCollections.observableArrayList();

    public AdminPane(MedCheckTcpClient client, AsyncTaskRunner taskRunner, Runnable onSessionExpired) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.onSessionExpired = onSessionExpired;

        setPadding(new Insets(20));
        setSpacing(12);

        Label title = new Label("Администрирование справочников");
        title.getStyleClass().add("page-title");

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(
                createSubstancesTab(),
                createDrugsTab(),
                createInteractionsTab(),
                createSourcesTab(),
                createAuditTab()
        );
        VBox.setVgrow(tabs, Priority.ALWAYS);

        getChildren().addAll(title, tabs);
    }

    public void refresh() {
        taskRunner.run(
                "Загрузка административных справочников...",
                () -> {
                    List<SubstanceDto> subs = client.adminListSubstances("");
                    List<DrugDto> drugList = client.adminListDrugs();
                    List<InteractionRuleDto> rules = client.adminListInteractions();
                    List<InteractionSourceDto> srcList = client.adminListSources();
                    List<AuditLogDto> logs = client.adminGetAuditLog();
                    return new AdminSnapshot(subs, drugList, rules, srcList, logs);
                },
                snap -> {
                    substances.setAll(snap.substances());
                    drugs.setAll(snap.drugs());
                    interactions.setAll(snap.interactions());
                    sources.setAll(snap.sources());
                    auditLogs.setAll(snap.logs());
                },
                err -> UiAlerts.showError("Ошибка загрузки данных администратора", err, onSessionExpired)
        );
    }

    private Tab createSubstancesTab() {
        TableView<SubstanceDto> table = new TableView<>(substances);
        TableColumn<SubstanceDto, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().id())));
        idCol.setPrefWidth(60);

        TableColumn<SubstanceDto, String> innCol = new TableColumn<>("МНН");
        innCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().innName()));
        innCol.setPrefWidth(260);

        TableColumn<SubstanceDto, String> descCol = new TableColumn<>("Описание");
        descCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().description() != null ? c.getValue().description() : ""));
        descCol.setPrefWidth(400);
        table.getColumns().addAll(idCol, innCol, descCol);

        TextField idField = new TextField();
        idField.setEditable(false);
        idField.setPromptText("Новое");
        TextField innField = new TextField();
        TextArea descArea = new TextArea();
        descArea.setPrefRowCount(2);

        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            if (sel != null) {
                idField.setText(String.valueOf(sel.id()));
                innField.setText(sel.innName());
                descArea.setText(sel.description() != null ? sel.description() : "");
            }
        });

        Button clearBtn = new Button("Новое МНН");
        clearBtn.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            idField.clear();
            innField.clear();
            descArea.clear();
        });

        Button saveBtn = new Button("Сохранить МНН");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setOnAction(e -> {
            Long id = idField.getText().isBlank() ? null : Long.parseLong(idField.getText());
            taskRunner.run(
                    "Сохранение МНН...",
                    () -> client.adminSaveSubstance(new SaveSubstanceRequest(id, innField.getText(), descArea.getText())),
                    saved -> {
                        clearBtn.fire();
                        refresh();
                    },
                    err -> UiAlerts.showError("Ошибка сохранения МНН", err, onSessionExpired)
            );
        });

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.add(new Label("ID:"), 0, 0);
        form.add(idField, 1, 0);
        form.add(new Label("МНН:"), 0, 1);
        form.add(innField, 1, 1);
        form.add(new Label("Описание:"), 0, 2);
        form.add(descArea, 1, 2);
        form.add(new HBox(10, saveBtn, clearBtn), 1, 3);

        VBox root = new VBox(12, table, form);
        root.setPadding(new Insets(12));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Вещества (МНН)", root);
    }

    private Tab createDrugsTab() {
        TableView<DrugDto> table = new TableView<>(drugs);
        TableColumn<DrugDto, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().id())));
        idCol.setPrefWidth(55);

        TableColumn<DrugDto, String> brandCol = new TableColumn<>("Препарат");
        brandCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().brandName()));
        brandCol.setPrefWidth(190);

        TableColumn<DrugDto, String> statusCol = new TableColumn<>("Статус");
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status().name()));
        statusCol.setPrefWidth(90);

        TableColumn<DrugDto, String> innCol = new TableColumn<>("Состав (МНН)");
        innCol.setCellValueFactory(c -> new SimpleStringProperty(MedicationsPane.formatSubstances(c.getValue())));
        innCol.setPrefWidth(360);
        table.getColumns().addAll(idCol, brandCol, statusCol, innCol);

        TextField idField = new TextField();
        idField.setEditable(false);
        idField.setPromptText("Новый");
        TextField brandField = new TextField();
        TextField formField = new TextField();
        TextField strengthField = new TextField();
        ComboBox<EntityStatus> statusCombo = new ComboBox<>(FXCollections.observableArrayList(EntityStatus.values()));
        statusCombo.setValue(EntityStatus.ACTIVE);
        TextField descField = new TextField();

        ObservableList<DrugSubstanceInputDto> selectedIngredients = FXCollections.observableArrayList();
        ListView<DrugSubstanceInputDto> ingredientsList = new ListView<>(selectedIngredients);
        ingredientsList.setPrefHeight(90);
        ingredientsList.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(DrugSubstanceInputDto item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String name = substances.stream()
                            .filter(s -> s.id().equals(item.substanceId()))
                            .map(SubstanceDto::innName)
                            .findFirst()
                            .orElse("ID=" + item.substanceId());
                    setText(name + (item.amount() != null ? " — " + item.amount() + " " + (item.unit() != null ? item.unit() : "") : ""));
                }
            }
        });

        ComboBox<SubstanceDto> subPicker = new ComboBox<>(substances);
        subPicker.setConverter(substanceConverter());
        TextField amountField = new TextField();
        amountField.setPromptText("Доза (число)");
        amountField.setPrefWidth(90);
        TextField unitField = new TextField("мг");
        unitField.setPrefWidth(55);

        Button addIngBtn = new Button("+ МНН");
        addIngBtn.setOnAction(e -> {
            SubstanceDto chosen = subPicker.getValue();
            if (chosen == null) {
                return;
            }
            BigDecimal amt = null;
            if (!amountField.getText().isBlank()) {
                try {
                    amt = new BigDecimal(amountField.getText().trim().replace(',', '.'));
                } catch (NumberFormatException ex) {
                    UiAlerts.showWarning("Ошибка числа", "Некорректная дозировка.");
                    return;
                }
            }
            selectedIngredients.removeIf(x -> x.substanceId().equals(chosen.id()));
            selectedIngredients.add(new DrugSubstanceInputDto(chosen.id(), amt, unitField.getText().trim()));
        });

        Button removeIngBtn = new Button("Удалить МНН");
        removeIngBtn.setOnAction(e -> {
            DrugSubstanceInputDto sel = ingredientsList.getSelectionModel().getSelectedItem();
            if (sel != null) {
                selectedIngredients.remove(sel);
            }
        });

        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            if (sel != null) {
                idField.setText(String.valueOf(sel.id()));
                brandField.setText(sel.brandName());
                formField.setText(sel.dosageForm());
                strengthField.setText(sel.strength());
                statusCombo.setValue(sel.status());
                descField.setText(sel.description() != null ? sel.description() : "");
                selectedIngredients.setAll(sel.substances().stream()
                        .map(s -> new DrugSubstanceInputDto(s.substanceId(), s.amount(), s.unit()))
                        .toList());
            }
        });

        Button clearBtn = new Button("Новый препарат");
        clearBtn.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            idField.clear();
            brandField.clear();
            formField.clear();
            strengthField.clear();
            statusCombo.setValue(EntityStatus.ACTIVE);
            descField.clear();
            selectedIngredients.clear();
        });

        Button saveBtn = new Button("Сохранить препарат");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setOnAction(e -> {
            Long id = idField.getText().isBlank() ? null : Long.parseLong(idField.getText());
            SaveDrugRequest req = new SaveDrugRequest(
                    id,
                    brandField.getText(),
                    formField.getText(),
                    strengthField.getText(),
                    descField.getText(),
                    statusCombo.getValue(),
                    new ArrayList<>(selectedIngredients)
            );
            taskRunner.run(
                    "Сохранение препарата...",
                    () -> client.adminSaveDrug(req),
                    saved -> {
                        clearBtn.fire();
                        refresh();
                    },
                    err -> UiAlerts.showError("Ошибка сохранения препарата", err, onSessionExpired)
            );
        });

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.add(new Label("ID:"), 0, 0);
        form.add(idField, 1, 0);
        form.add(new Label("Статус:"), 2, 0);
        form.add(statusCombo, 3, 0);
        form.add(new Label("Название:"), 0, 1);
        form.add(brandField, 1, 1);
        form.add(new Label("Форма:"), 2, 1);
        form.add(formField, 3, 1);
        form.add(new Label("Дозировка:"), 0, 2);
        form.add(strengthField, 1, 2);
        form.add(new Label("Описание:"), 2, 2);
        form.add(descField, 3, 2);
        form.add(new Label("Добавить МНН:"), 0, 3);
        form.add(new HBox(6, subPicker, amountField, unitField, addIngBtn, removeIngBtn), 1, 3, 3, 1);
        form.add(ingredientsList, 1, 4, 3, 1);
        form.add(new HBox(10, saveBtn, clearBtn), 1, 5, 3, 1);

        VBox root = new VBox(12, table, form);
        root.setPadding(new Insets(12));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Препараты", root);
    }

    private Tab createInteractionsTab() {
        TableView<InteractionRuleDto> table = new TableView<>(interactions);
        TableColumn<InteractionRuleDto, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().id())));
        idCol.setPrefWidth(50);

        TableColumn<InteractionRuleDto, String> pairCol = new TableColumn<>("Пара МНН");
        pairCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().substanceAName() + " + " + c.getValue().substanceBName()));
        pairCol.setPrefWidth(280);

        TableColumn<InteractionRuleDto, String> sevCol = new TableColumn<>("Риск");
        sevCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().severity().name()));
        sevCol.setPrefWidth(130);

        TableColumn<InteractionRuleDto, String> statusCol = new TableColumn<>("Статус");
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status().name()));
        statusCol.setPrefWidth(90);

        TableColumn<InteractionRuleDto, String> srcCol = new TableColumn<>("Источники");
        srcCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().sources().stream().map(InteractionSourceDto::name).collect(Collectors.joining("; "))));
        srcCol.setPrefWidth(220);

        table.getColumns().addAll(idCol, pairCol, sevCol, statusCol, srcCol);

        TextField idField = new TextField();
        idField.setEditable(false);
        idField.setPromptText("Новое");
        ComboBox<SubstanceDto> subACombo = new ComboBox<>(substances);
        subACombo.setConverter(substanceConverter());
        ComboBox<SubstanceDto> subBCombo = new ComboBox<>(substances);
        subBCombo.setConverter(substanceConverter());
        ComboBox<SeverityLevel> sevCombo = new ComboBox<>(FXCollections.observableArrayList(SeverityLevel.values()));
        sevCombo.setValue(SeverityLevel.MODERATE);
        ComboBox<EntityStatus> statusCombo = new ComboBox<>(FXCollections.observableArrayList(EntityStatus.values()));
        statusCombo.setValue(EntityStatus.ACTIVE);
        TextArea descArea = new TextArea();
        descArea.setPrefRowCount(2);
        TextArea recArea = new TextArea();
        recArea.setPrefRowCount(2);

        ListView<InteractionSourceDto> sourceList = new ListView<>(sources);
        sourceList.setPrefHeight(75);
        sourceList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        sourceList.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(InteractionSourceDto item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.name() + " (" + item.version() + ")");
            }
        });

        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            if (sel != null) {
                idField.setText(String.valueOf(sel.id()));
                substances.stream().filter(s -> s.id().equals(sel.substanceAId())).findFirst().ifPresent(subACombo::setValue);
                substances.stream().filter(s -> s.id().equals(sel.substanceBId())).findFirst().ifPresent(subBCombo::setValue);
                sevCombo.setValue(sel.severity());
                statusCombo.setValue(sel.status());
                descArea.setText(sel.description());
                recArea.setText(sel.recommendation());
                sourceList.getSelectionModel().clearSelection();
                for (int i = 0; i < sources.size(); i++) {
                    InteractionSourceDto src = sources.get(i);
                    if (sel.sources().stream().anyMatch(x -> x.id().equals(src.id()))) {
                        sourceList.getSelectionModel().select(i);
                    }
                }
            }
        });

        Button clearBtn = new Button("Новое правило");
        clearBtn.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            idField.clear();
            descArea.clear();
            recArea.clear();
            statusCombo.setValue(EntityStatus.ACTIVE);
            sourceList.getSelectionModel().clearSelection();
        });

        Button saveBtn = new Button("Сохранить правило");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setOnAction(e -> {
            if (subACombo.getValue() == null || subBCombo.getValue() == null) {
                UiAlerts.showWarning("Проверка ввода", "Выберите оба действующих вещества (МНН).");
                return;
            }
            Long id = idField.getText().isBlank() ? null : Long.parseLong(idField.getText());
            List<Long> srcIds = sourceList.getSelectionModel().getSelectedItems().stream()
                    .map(InteractionSourceDto::id)
                    .toList();
            SaveInteractionRequest req = new SaveInteractionRequest(
                    id,
                    subACombo.getValue().id(),
                    subBCombo.getValue().id(),
                    sevCombo.getValue(),
                    descArea.getText(),
                    recArea.getText(),
                    statusCombo.getValue(),
                    srcIds
            );
            taskRunner.run(
                    "Сохранение правила...",
                    () -> client.adminSaveInteraction(req),
                    saved -> {
                        clearBtn.fire();
                        refresh();
                    },
                    err -> UiAlerts.showError("Ошибка сохранения правила", err, onSessionExpired)
            );
        });

        Button deactivateBtn = new Button("Деактивировать выбранное");
        deactivateBtn.getStyleClass().add("danger-button");
        deactivateBtn.setOnAction(e -> {
            InteractionRuleDto sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                return;
            }
            taskRunner.run(
                    "Деактивация правила...",
                    () -> client.adminDeactivateInteraction(sel.id()),
                    updated -> refresh(),
                    err -> UiAlerts.showError("Ошибка деактивации", err, onSessionExpired)
            );
        });

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.add(new Label("ID:"), 0, 0);
        form.add(idField, 1, 0);
        form.add(new Label("Уровень риска:"), 2, 0);
        form.add(sevCombo, 3, 0);
        form.add(new Label("Вещество A:"), 0, 1);
        form.add(subACombo, 1, 1);
        form.add(new Label("Вещество B:"), 2, 1);
        form.add(subBCombo, 3, 1);
        form.add(new Label("Статус:"), 0, 2);
        form.add(statusCombo, 1, 2);
        form.add(new Label("Источники (Ctrl+клик):"), 2, 2);
        form.add(sourceList, 3, 2);
        form.add(new Label("Описание:"), 0, 3);
        form.add(descArea, 1, 3, 3, 1);
        form.add(new Label("Рекомендация:"), 0, 4);
        form.add(recArea, 1, 4, 3, 1);
        form.add(new HBox(10, saveBtn, clearBtn, deactivateBtn), 1, 5, 3, 1);

        VBox root = new VBox(12, table, form);
        root.setPadding(new Insets(12));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Правила взаимодействий", root);
    }

    private Tab createSourcesTab() {
        TableView<InteractionSourceDto> table = new TableView<>(sources);
        TableColumn<InteractionSourceDto, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().id())));
        idCol.setPrefWidth(55);

        TableColumn<InteractionSourceDto, String> nameCol = new TableColumn<>("Название источника");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        nameCol.setPrefWidth(280);

        TableColumn<InteractionSourceDto, String> verCol = new TableColumn<>("Версия");
        verCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().version()));
        verCol.setPrefWidth(120);

        TableColumn<InteractionSourceDto, String> urlCol = new TableColumn<>("Ссылка");
        urlCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().referenceUrl() != null ? c.getValue().referenceUrl() : ""));
        urlCol.setPrefWidth(260);
        table.getColumns().addAll(idCol, nameCol, verCol, urlCol);

        TextField idField = new TextField();
        idField.setEditable(false);
        idField.setPromptText("Новый");
        TextField nameField = new TextField();
        TextField urlField = new TextField();
        TextField versionField = new TextField("v1.0-edu-test");
        DatePicker pubDatePicker = new DatePicker();

        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            if (sel != null) {
                idField.setText(String.valueOf(sel.id()));
                nameField.setText(sel.name());
                urlField.setText(sel.referenceUrl() != null ? sel.referenceUrl() : "");
                versionField.setText(sel.version());
                pubDatePicker.setValue(sel.publicationDate());
            }
        });

        Button clearBtn = new Button("Новый источник");
        clearBtn.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            idField.clear();
            nameField.clear();
            urlField.clear();
            pubDatePicker.setValue(null);
        });

        Button saveBtn = new Button("Сохранить источник");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setOnAction(e -> {
            Long id = idField.getText().isBlank() ? null : Long.parseLong(idField.getText());
            SaveSourceRequest req = new SaveSourceRequest(
                    id, nameField.getText(), urlField.getText(), pubDatePicker.getValue(), versionField.getText()
            );
            taskRunner.run(
                    "Сохранение источника...",
                    () -> client.adminSaveSource(req),
                    saved -> {
                        clearBtn.fire();
                        refresh();
                    },
                    err -> UiAlerts.showError("Ошибка сохранения источника", err, onSessionExpired)
            );
        });

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.add(new Label("ID:"), 0, 0);
        form.add(idField, 1, 0);
        form.add(new Label("Версия:"), 2, 0);
        form.add(versionField, 3, 0);
        form.add(new Label("Название:"), 0, 1);
        form.add(nameField, 1, 1, 3, 1);
        form.add(new Label("URL / Ссылка:"), 0, 2);
        form.add(urlField, 1, 2);
        form.add(new Label("Дата публикации:"), 2, 2);
        form.add(pubDatePicker, 3, 2);
        form.add(new HBox(10, saveBtn, clearBtn), 1, 3, 3, 1);

        VBox root = new VBox(12, table, form);
        root.setPadding(new Insets(12));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Источники", root);
    }

    private Tab createAuditTab() {
        TableView<AuditLogDto> table = new TableView<>(auditLogs);
        TableColumn<AuditLogDto, String> timeCol = new TableColumn<>("Время");
        timeCol.setCellValueFactory(c -> new SimpleStringProperty(UiAlerts.formatInstant(c.getValue().createdAt())));
        timeCol.setPrefWidth(135);

        TableColumn<AuditLogDto, String> actorCol = new TableColumn<>("Пользователь");
        actorCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().actorLogin()));
        actorCol.setPrefWidth(110);

        TableColumn<AuditLogDto, String> actCol = new TableColumn<>("Действие");
        actCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().action()));
        actCol.setPrefWidth(190);

        TableColumn<AuditLogDto, String> entCol = new TableColumn<>("Сущность");
        entCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().entityType() + "#" + c.getValue().entityId()));
        entCol.setPrefWidth(160);

        TableColumn<AuditLogDto, String> detCol = new TableColumn<>("Детали");
        detCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().details()));
        detCol.setPrefWidth(290);

        table.getColumns().addAll(timeCol, actorCol, actCol, entCol, detCol);

        Button refreshBtn = new Button("Обновить журнал");
        refreshBtn.setOnAction(e -> refresh());

        VBox root = new VBox(10, refreshBtn, table);
        root.setPadding(new Insets(12));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Журнал аудита", root);
    }

    private static StringConverter<SubstanceDto> substanceConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(SubstanceDto s) {
                return s != null ? s.innName() : "";
            }

            @Override
            public SubstanceDto fromString(String string) {
                return null;
            }
        };
    }

    private record AdminSnapshot(
            List<SubstanceDto> substances,
            List<DrugDto> drugs,
            List<InteractionRuleDto> interactions,
            List<InteractionSourceDto> sources,
            List<AuditLogDto> logs) {
    }
}