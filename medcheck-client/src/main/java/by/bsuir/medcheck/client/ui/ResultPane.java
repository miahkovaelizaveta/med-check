package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.client.network.MedCheckTcpClient;
import by.bsuir.medcheck.client.task.AsyncTaskRunner;
import by.bsuir.medcheck.common.dto.AddUserMedicationRequest;
import by.bsuir.medcheck.common.dto.CheckItemDto;
import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.CheckResultItemDto;
import by.bsuir.medcheck.common.dto.MedicationFindingGroupDto;
import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Comparator;
import java.util.Objects;

public class ResultPane extends VBox {

    private final MedCheckTcpClient client;
    private final AsyncTaskRunner taskRunner;
    private final ClientSessionModel session;
    private final Runnable onSessionExpired;

    private final Label summaryHeadline = new Label("Нет активного результата проверки");
    private final Label drugHeroLabel = new Label("");
    private final Label metaLabel = new Label("");
    private final Label summaryBadge = new Label("");
    private final VBox summaryCard = new VBox(8);

    private final Label disclaimerLabel = new Label("");
    private final VBox contentBox = new VBox(12);
    private final Button addAfterCheckBtn = new Button("Добавить этот препарат в «Мои препараты»");

    public ResultPane(
            MedCheckTcpClient client,
            AsyncTaskRunner taskRunner,
            ClientSessionModel session,
            Runnable onSessionExpired) {
        this.client = client;
        this.taskRunner = taskRunner;
        this.session = session;
        this.onSessionExpired = onSessionExpired;

        setPadding(new Insets(20));
        setSpacing(12);

        Label title = new Label("Результат проверки совместимости");
        title.getStyleClass().add("page-title");

        summaryHeadline.getStyleClass().add("section-title");
        drugHeroLabel.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #173B4D;");
        metaLabel.getStyleClass().add("secondary-text");

        summaryBadge.getStyleClass().add("risk-badge");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox topRow = new HBox(10, drugHeroLabel, spacer, summaryBadge);
        topRow.setAlignment(Pos.CENTER_LEFT);

        addAfterCheckBtn.getStyleClass().add("primary-button");
        addAfterCheckBtn.setVisible(false);
        addAfterCheckBtn.setManaged(false);
        addAfterCheckBtn.setOnAction(e -> addCheckedDrugSeparately());

        summaryCard.getStyleClass().add("card");
        summaryCard.getChildren().addAll(summaryHeadline, topRow, metaLabel, addAfterCheckBtn);

        disclaimerLabel.setWrapText(true);
        disclaimerLabel.getStyleClass().add("disclaimer-banner");
        disclaimerLabel.setVisible(false);
        disclaimerLabel.setManaged(false);

        ScrollPane scroll = new ScrollPane(contentBox);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(title, summaryCard, disclaimerLabel, scroll);
    }

    public void displayReport(CheckReportDto report) {
        contentBox.getChildren().clear();
        if (report == null) {
            summaryHeadline.setText("Итог проверки не выбран");
            drugHeroLabel.setText("");
            metaLabel.setText("Выполните новую проверку в разделе «Проверка» или откройте запись в разделе «История».");
            summaryBadge.setVisible(false);
            summaryBadge.setManaged(false);
            disclaimerLabel.setVisible(false);
            disclaimerLabel.setManaged(false);
            addAfterCheckBtn.setVisible(false);
            addAfterCheckBtn.setManaged(false);
            return;
        }

        summaryHeadline.setText("Итог проверки №" + report.getCheckId());
        drugHeroLabel.setText(report.getNewDrugName());
        metaLabel.setText("Дата проверки: " + UiAlerts.formatInstant(report.getCheckedAt())
                + "   ·   Версия справочника: " + report.getCatalogVersion());

        configureOverallBadge(report);

        disclaimerLabel.setText(report.getDisclaimer());
        disclaimerLabel.setVisible(true);
        disclaimerLabel.setManaged(true);

        addAfterCheckBtn.setVisible(report.getNewDrugId() != null);
        addAfterCheckBtn.setManaged(report.getNewDrugId() != null);

        VBox snapshotCard = new VBox(6);
        snapshotCard.getStyleClass().add("card");
        Label snapshotTitle = new Label("Состав списка препаратов на момент проверки");
        snapshotTitle.getStyleClass().add("section-title");
        snapshotCard.getChildren().add(snapshotTitle);
        for (CheckItemDto item : report.getItems()) {
            String prefix = "NEW_DRUG".equals(item.itemRole()) ? "Проверяемый препарат: " : "Текущий препарат: ";
            Label itemLabel = new Label("•  " + prefix + item.drugNameSnapshot());
            if ("NEW_DRUG".equals(item.itemRole())) {
                itemLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #173B4D;");
            }
            snapshotCard.getChildren().add(itemLabel);
        }
        contentBox.getChildren().add(snapshotCard);

        if (report.getGroupedFindings() != null && !report.getGroupedFindings().isEmpty()) {
            for (MedicationFindingGroupDto group : report.getGroupedFindings()) {
                VBox groupBox = new VBox(10);
                groupBox.getStyleClass().add("card");
                Label groupTitle = new Label("Препарат из списка: " + group.drugName());
                groupTitle.getStyleClass().add("section-title");
                groupBox.getChildren().add(groupTitle);

                for (CheckResultItemDto finding : group.findings()) {
                    groupBox.getChildren().add(buildFindingCard(finding));
                }
                contentBox.getChildren().add(groupBox);
            }
        } else {
            for (CheckResultItemDto finding : report.getResults()) {
                contentBox.getChildren().add(buildFindingCard(finding));
            }
        }
    }

    private void configureOverallBadge(CheckReportDto report) {
        summaryBadge.setVisible(true);
        summaryBadge.setManaged(true);
        summaryBadge.getStyleClass().removeAll("risk-low", "risk-moderate", "risk-high", "risk-none", "risk-duplicate");

        long interactionsCount = report.getResults().stream()
                .filter(r -> r.resultType() == AnalysisResultType.INTERACTION)
                .count();
        long duplicatesCount = report.getResults().stream()
                .filter(r -> r.resultType() == AnalysisResultType.DUPLICATE_SUBSTANCE)
                .count();

        SeverityLevel maxSeverity = report.getResults().stream()
                .map(CheckResultItemDto::severity)
                .filter(Objects::nonNull)
                .max(Comparator.comparingInt(Enum::ordinal))
                .orElse(null);

        if (maxSeverity == SeverityLevel.CONTRAINDICATED || maxSeverity == SeverityLevel.MAJOR) {
            summaryBadge.setText("Высокий риск (" + maxSeverity.name() + ") · Найдено: " + interactionsCount);
            summaryBadge.getStyleClass().add("risk-high");
        } else if (maxSeverity == SeverityLevel.MODERATE) {
            summaryBadge.setText("Умеренный риск · Найдено: " + interactionsCount);
            summaryBadge.getStyleClass().add("risk-moderate");
        } else if (maxSeverity == SeverityLevel.MINOR) {
            summaryBadge.setText("Незначительный риск · Найдено: " + interactionsCount);
            summaryBadge.getStyleClass().add("risk-low");
        } else if (duplicatesCount > 0) {
            summaryBadge.setText("Дублирование МНН: " + duplicatesCount);
            summaryBadge.getStyleClass().add("risk-duplicate");
        } else {
            summaryBadge.setText("Взаимодействия в справочнике не найдены");
            summaryBadge.getStyleClass().add("risk-none");
        }
    }

    private VBox buildFindingCard(CheckResultItemDto finding) {
        VBox box = new VBox(6);
        box.getStyleClass().add("finding-card");
        box.getStyleClass().add(resolveFindingCssClass(finding));

        String typeText = switch (finding.resultType()) {
            case INTERACTION -> "МЕЖЛЕКАРСТВЕННОЕ ВЗАИМОДЕЙСТВИЕ ("
                    + formatSeverity(finding.severity()) + ")";
            case DUPLICATE_SUBSTANCE -> "ДУБЛИРОВАНИЕ ДЕЙСТВУЮЩЕГО ВЕЩЕСТВА (МНН)";
            case NO_INTERACTION_FOUND -> "ВЗАИМОДЕЙСТВИЕ НЕ НАЙДЕНО В СПРАВОЧНИКЕ";
            case INSUFFICIENT_DATA -> "НЕДОСТАТОЧНО СПРАВОЧНЫХ ДАННЫХ";
        };

        Label typeLabel = new Label(typeText);
        typeLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        box.getChildren().add(typeLabel);

        if (finding.substances() != null && !finding.substances().isBlank()) {
            Label subLabel = new Label("Действующие вещества (МНН): " + finding.substances());
            subLabel.setStyle("-fx-font-weight: bold;");
            box.getChildren().add(subLabel);
        }
        if (finding.relatedDrugName() != null && !finding.relatedDrugName().isBlank()) {
            box.getChildren().add(new Label("Препарат из списка: " + finding.relatedDrugName()));
        }

        Label descLabel = new Label("Описание: " + finding.description());
        descLabel.setWrapText(true);
        box.getChildren().add(descLabel);

        if (finding.recommendation() != null && !finding.recommendation().isBlank()) {
            VBox recBox = new VBox(2);
            recBox.setPadding(new Insets(6, 10, 6, 10));
            recBox.setStyle("-fx-background-color: rgba(255,255,255,0.65); -fx-background-radius: 6;");
            Label recTitle = new Label("Справочная рекомендация:");
            recTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
            Label recLabel = new Label(finding.recommendation());
            recLabel.setWrapText(true);
            recBox.getChildren().addAll(recTitle, recLabel);
            box.getChildren().add(recBox);
        }

        if (finding.source() != null && !finding.source().isBlank()) {
            Label srcLabel = new Label("Источник: " + finding.source());
            srcLabel.setWrapText(true);
            srcLabel.getStyleClass().add("secondary-text");
            box.getChildren().add(srcLabel);
        }

        return box;
    }

    private String formatSeverity(SeverityLevel level) {
        if (level == null) {
            return "Не указан";
        }
        return switch (level) {
            case MINOR -> "MINOR — низкий риск";
            case MODERATE -> "MODERATE — средний риск";
            case MAJOR -> "MAJOR — высокий риск";
            case CONTRAINDICATED -> "CONTRAINDICATED — противопоказано";
        };
    }

    private String resolveFindingCssClass(CheckResultItemDto finding) {
        if (finding.resultType() == AnalysisResultType.DUPLICATE_SUBSTANCE) {
            return "risk-duplicate";
        }
        if (finding.resultType() == AnalysisResultType.NO_INTERACTION_FOUND
                || finding.resultType() == AnalysisResultType.INSUFFICIENT_DATA) {
            return "risk-none";
        }
        if (finding.severity() == SeverityLevel.CONTRAINDICATED || finding.severity() == SeverityLevel.MAJOR) {
            return "risk-high";
        }
        if (finding.severity() == SeverityLevel.MODERATE) {
            return "risk-moderate";
        }
        return "risk-low";
    }

    private void addCheckedDrugSeparately() {
        CheckReportDto report = session.getLastReport();
        if (report == null || report.getNewDrugId() == null) {
            return;
        }
        boolean ok = UiAlerts.confirm(
                "Отдельное добавление в список",
                "Добавить '" + report.getNewDrugName() + "' в ваш текущий список принимаемых препаратов?"
        );
        if (!ok) {
            return;
        }
        taskRunner.run(
                "Добавление препарата в список...",
                () -> client.addUserMedication(new AddUserMedicationRequest(report.getNewDrugId(), null, null)),
                added -> UiAlerts.showInfo("Готово", "Препарат добавлен в «Мои препараты»."),
                err -> UiAlerts.showError("Не удалось добавить препарат", err, onSessionExpired)
        );
    }
}