package ru.itmo.TolstovaUrsu.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import ru.itmo.TolstovaUrsu.domain.MeasurementParam;
import ru.itmo.TolstovaUrsu.domain.Report;
import ru.itmo.TolstovaUrsu.domain.ReportLine;
import ru.itmo.TolstovaUrsu.domain.ReportStatus;
import ru.itmo.TolstovaUrsu.service.ReportService;
import ru.itmo.TolstovaUrsu.storage.AppStorage;
import ru.itmo.TolstovaUrsu.validation.ValidationException;

import java.io.File;
import java.util.List;

/**
 * Главное окно — паттерн Master-Detail.
 *
 * Левая панель (master): таблица отчётов.
 * Правая панель (detail): карточка выбранного отчёта + таблица его строк.
 */
public class MainWindow {

    private final ReportService service = ServiceLocator.getService();
    private final AppStorage storage = ServiceLocator.getStorage();

    // master
    private final ObservableList<Report>     reportData = FXCollections.observableArrayList();
    private TableView<Report>                reportTable;

    // detail
    private final ObservableList<ReportLine> lineData   = FXCollections.observableArrayList();
    private TableView<ReportLine>            lineTable;

    // detail labels
    private Label lblName, lblStatus, lblSample, lblOwner, lblSigned, lblLines;

    // detail buttons
    private Button btnAddLine, btnEditLine, btnDelLine;
    private Button btnFinalize, btnSign;

    public Scene buildScene() {

        // ═══ TOOLBAR ═══
        Button btnCreate  = new Button("➕ Новый отчёт");
        Button btnDelete  = new Button("🗑 Удалить");
        Button btnRefresh = new Button("🔄 Обновить");
        Button btnSave    = new Button("💾 Сохранить XML");
        Button btnLoad    = new Button("📂 Загрузить XML");
        ToolBar toolbar = new ToolBar(
                btnCreate, btnDelete, new Separator(),
                btnRefresh, new Separator(),
                btnSave, btnLoad);

        // ═══ MASTER (left) ═══
        reportTable = buildReportTable();
        reportTable.setItems(reportData);
        reportTable.setPlaceholder(new Label("Нет отчётов. Нажмите «Новый отчёт»."));
        VBox masterBox = new VBox(4, new Label("Отчёты:"), reportTable);
        masterBox.setPadding(new Insets(8));
        VBox.setVgrow(reportTable, Priority.ALWAYS);

        // ═══ DETAIL (right) ═══
        VBox detailBox = buildDetailPanel();

        // ═══ SPLIT ═══
        SplitPane split = new SplitPane(masterBox, detailBox);
        split.setOrientation(Orientation.HORIZONTAL);
        split.setDividerPositions(0.38);

        // ═══ STATUS BAR ═══
        Label statusBar = new Label("Готово");

        BorderPane root = new BorderPane();
        root.setTop(toolbar);
        root.setCenter(split);
        root.setBottom(statusBar);
        BorderPane.setMargin(statusBar, new Insets(4, 8, 4, 8));

        // ═══ EVENTS ═══

        reportTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> refreshDetail(sel));

        // Создать отчёт
        btnCreate.setOnAction(e -> {
            ReportDialog dlg = new ReportDialog(null);
            dlg.showAndWait().ifPresent(data -> {
                try {
                    service.createReportBySample(data.name(), data.sampleId());
                    refreshMaster();
                    statusBar.setText("Отчёт создан");
                } catch (ValidationException ex) {
                    showError(ex.getMessage());
                }
            });
        });

        // Удалить отчёт
        btnDelete.setOnAction(e -> {
            Report sel = selectedReport();
            if (sel == null) { showError("Выберите отчёт для удаления"); return; }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Удалить отчёт «" + sel.getName() + "» и все его строки?",
                    ButtonType.OK, ButtonType.CANCEL);
            confirm.setHeaderText(null);
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.OK) {
                    try {
                        service.deleteReport(sel.getId());
                        refreshMaster();
                        clearDetail();
                        statusBar.setText("Отчёт удалён");
                    } catch (ValidationException ex) {
                        showError(ex.getMessage());
                    }
                }
            });
        });

        btnRefresh.setOnAction(e -> {
            Report sel = selectedReport();
            refreshMaster();
            if (sel != null)
                service.getById(sel.getId()).ifPresent(this::refreshDetail);
            else
                clearDetail();
            statusBar.setText("Данные обновлены");
        });

        btnSave.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Сохранить данные");
            fc.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("XML файлы", "*.xml"));
            fc.setInitialFileName("reports.xml");
            File file = fc.showSaveDialog(null);
            if (file != null) {
                try {
                    storage.save(file.getAbsolutePath());
                    statusBar.setText("Сохранено: " + file.getName());
                } catch (Exception ex) {
                    showError("Ошибка сохранения: " + ex.getMessage());
                }
            }
        });

        btnLoad.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Загрузить данные");
            fc.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("XML файлы", "*.xml"));
            File file = fc.showOpenDialog(null);
            if (file != null) {
                try {
                    storage.load(file.getAbsolutePath());
                    refreshMaster();
                    clearDetail();
                    statusBar.setText("Загружено: " + file.getName());
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }
        });

        // Добавить строку
        btnAddLine.setOnAction(e -> {
            Report sel = selectedReport();
            if (sel == null) return;
            ReportLineDialog dlg = new ReportLineDialog(null);
            dlg.showAndWait().ifPresent(data -> {
                try {
                    double val = Double.parseDouble(data.value());
                    MeasurementParam param = MeasurementParam.fromString(data.param());
                    service.addLine(sel.getId(), param, val, data.unit());
                    refreshDetail(service.getById(sel.getId()).orElse(sel));
                    statusBar.setText("Строка добавлена");
                } catch (NumberFormatException ex) {
                    showError("Ошибка: значение должно быть числом");
                } catch (ValidationException ex) {
                    showError(ex.getMessage());
                }
            });
        });

        // Редактировать строку
        btnEditLine.setOnAction(e -> {
            ReportLine sel = lineTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showError("Выберите строку для редактирования"); return; }
            ReportLineDialog dlg = new ReportLineDialog(sel);
            dlg.showAndWait().ifPresent(data -> {
                try {
                    service.updateLine(sel.getId(), "param", data.param());
                    service.updateLine(sel.getId(), "value", data.value());
                    service.updateLine(sel.getId(), "unit",  data.unit());
                    refreshDetail(service.getById(sel.getReportId()).orElse(null));
                    statusBar.setText("Строка обновлена");
                } catch (ValidationException ex) {
                    showError(ex.getMessage());
                }
            });
        });

        // Удалить строку
        btnDelLine.setOnAction(e -> {
            ReportLine sel = lineTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showError("Выберите строку для удаления"); return; }
            try {
                service.deleteLine(sel.getId());
                refreshDetail(service.getById(sel.getReportId()).orElse(null));
                statusBar.setText("Строка удалена");
            } catch (ValidationException ex) {
                showError(ex.getMessage());
            }
        });

        // Finalize
        btnFinalize.setOnAction(e -> {
            Report sel = selectedReport();
            if (sel == null) return;
            try {
                service.finalizeReport(sel.getId());
                refreshMaster();
                refreshDetail(service.getById(sel.getId()).orElse(null));
                statusBar.setText("Отчёт переведён в FINAL");
            } catch (ValidationException ex) {
                showError(ex.getMessage());
            }
        });

        // Sign
        btnSign.setOnAction(e -> {
            Report sel = selectedReport();
            if (sel == null) return;
            try {
                service.signReport(sel.getId(), "ursu");
                refreshMaster();
                refreshDetail(service.getById(sel.getId()).orElse(null));
                statusBar.setText("Отчёт подписан");
            } catch (ValidationException ex) {
                showError(ex.getMessage());
            }
        });

        refreshMaster();

        return new Scene(root, 1050, 640);
    }

    // ─── master table ────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private TableView<Report> buildReportTable() {
        TableView<Report> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Report, Long>   colId     = new TableColumn<>("ID");
        TableColumn<Report, String> colName   = new TableColumn<>("Название");
        TableColumn<Report, String> colStatus = new TableColumn<>("Статус");
        TableColumn<Report, String> colOwner  = new TableColumn<>("Автор");

        colId    .setCellValueFactory(new PropertyValueFactory<>("id"));
        colName  .setCellValueFactory(new PropertyValueFactory<>("name"));
        colStatus.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getStatus().name()));
        colOwner .setCellValueFactory(new PropertyValueFactory<>("ownerUsername"));

        colId.setMaxWidth(45); colId.setMinWidth(35);

        // цветовая индикация статуса
        tv.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Report r, boolean empty) {
                super.updateItem(r, empty);
                if (r == null || empty) {
                    setStyle("");
                } else {
                    setStyle(switch (r.getStatus()) {
                        case SIGNED -> "-fx-background-color: #e8f5e9;";
                        case FINAL  -> "-fx-background-color: #fff8e1;";
                        default     -> "";
                    });
                }
            }
        });

        tv.getColumns().addAll(colId, colName, colStatus, colOwner);
        return tv;
    }

    // ─── detail panel ────────────────────────────────────────────────────

    private VBox buildDetailPanel() {
        lblName   = new Label("—");
        lblStatus = new Label("—");
        lblSample = new Label("—");
        lblOwner  = new Label("—");
        lblSigned = new Label("—");
        lblLines  = new Label("—");

        GridPane card = new GridPane();
        card.setHgap(12); card.setVgap(6);
        card.setPadding(new Insets(8, 8, 4, 8));
        card.add(bold("Название:"), 0, 0); card.add(lblName,   1, 0);
        card.add(bold("Статус:"),   0, 1); card.add(lblStatus, 1, 1);
        card.add(bold("Образец:"),  0, 2); card.add(lblSample, 1, 2);
        card.add(bold("Автор:"),    0, 3); card.add(lblOwner,  1, 3);
        card.add(bold("Подписан:"), 0, 4); card.add(lblSigned, 1, 4);
        card.add(bold("Строк:"),    0, 5); card.add(lblLines,  1, 5);

        btnAddLine  = new Button("➕ Добавить строку");
        btnEditLine = new Button("✏ Редактировать");
        btnDelLine  = new Button("🗑 Удалить строку");
        btnFinalize = new Button("📋 FINAL");
        btnSign     = new Button("✅ Подписать");

        HBox detailBtns = new HBox(6,
                btnAddLine, btnEditLine, btnDelLine,
                new Separator(), btnFinalize, btnSign);
        detailBtns.setPadding(new Insets(6, 8, 6, 8));

        lineTable = buildLineTable();
        lineTable.setItems(lineData);
        lineTable.setPlaceholder(new Label("Нет строк"));

        VBox detail = new VBox(6,
                new Label("Детали отчёта:"),
                card,
                detailBtns,
                new Separator(),
                new Label("Строки отчёта:"),
                lineTable);
        detail.setPadding(new Insets(8));
        VBox.setVgrow(lineTable, Priority.ALWAYS);
        return detail;
    }

    @SuppressWarnings("unchecked")
    private TableView<ReportLine> buildLineTable() {
        TableView<ReportLine> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<ReportLine, Long>   colId    = new TableColumn<>("ID");
        TableColumn<ReportLine, String> colParam = new TableColumn<>("Параметр");
        TableColumn<ReportLine, String> colVal   = new TableColumn<>("Значение");
        TableColumn<ReportLine, String> colUnit  = new TableColumn<>("Единицы");

        colId   .setCellValueFactory(new PropertyValueFactory<>("id"));
        colParam.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getParam().name()));
        colVal  .setCellValueFactory(cd ->
                new SimpleStringProperty(String.format("%.4f", cd.getValue().getValue())));
        colUnit .setCellValueFactory(new PropertyValueFactory<>("unit"));

        colId.setMaxWidth(55); colId.setMinWidth(40);
        tv.getColumns().addAll(colId, colParam, colVal, colUnit);
        return tv;
    }

    // ─── refresh helpers ─────────────────────────────────────────────────

    private void refreshMaster() {
        Report sel = selectedReport();
        reportData.setAll(service.getAllReports());
        if (sel != null)
            reportData.stream().filter(r -> r.getId() == sel.getId())
                    .findFirst().ifPresent(r -> reportTable.getSelectionModel().select(r));
    }

    private void refreshDetail(Report r) {
        if (r == null) { clearDetail(); return; }

        lblName  .setText(r.getName());
        lblStatus.setText(r.getStatus().name());
        lblSample.setText(r.getSampleId() > 0 ? String.valueOf(r.getSampleId()) : "—");
        lblOwner .setText(r.getOwnerUsername());
        lblSigned.setText(r.getSignedBy() != null ? r.getSignedBy() : "—");

        List<ReportLine> lines;
        try { lines = service.getLinesForReport(r.getId()); }
        catch (ValidationException e) { lines = List.of(); }
        lblLines.setText(String.valueOf(lines.size()));
        lineData.setAll(lines);

        boolean isDraft = r.getStatus() == ReportStatus.DRAFT;
        boolean isFinal = r.getStatus() == ReportStatus.FINAL;

        btnAddLine .setDisable(!isDraft);
        btnEditLine.setDisable(!isDraft);
        btnDelLine .setDisable(!isDraft);
        btnFinalize.setDisable(!isDraft);
        btnSign    .setDisable(!isFinal);
    }

    private void clearDetail() {
        lblName.setText("—"); lblStatus.setText("—"); lblSample.setText("—");
        lblOwner.setText("—"); lblSigned.setText("—"); lblLines.setText("—");
        lineData.clear();
        btnAddLine.setDisable(true); btnEditLine.setDisable(true);
        btnDelLine.setDisable(true); btnFinalize.setDisable(true);
        btnSign.setDisable(true);
    }

    // ─── utility ─────────────────────────────────────────────────────────

    private Report selectedReport() {
        return reportTable.getSelectionModel().getSelectedItem();
    }

    private static Label bold(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-weight: bold;");
        return l;
    }

    private static void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setTitle("Ошибка");
        a.setHeaderText(null);
        a.showAndWait();
    }
}
