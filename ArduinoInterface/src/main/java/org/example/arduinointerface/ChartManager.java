package org.example.arduinointerface;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.shape.Circle;

public class ChartManager {
    // Константы
    private final int MAX_POINTS = 30; // количество точек
    private final int MAX_ROWS = 12;
    private final double TIME_STEP = 1; // Шаг по времени
    private final double TIME = -30.0; // Отчет времени на оси OX
    private final String X_AXIS_NAME = "t (c)";

    // Основные компоненты графиков
    private final XYChart.Series<Number, Number> series = new XYChart.Series<>();
    private final LineChart<Number, Number> chart;
    private final NumberAxis xAxis;
    private final NumberAxis yAxis;
    private final Label infoLabel;
    private final Circle trackerCircle;
    private final String yAxisName;
    // Элементы таблиц
    private Node plotBackground;
    private final TableView<ChartRow> table;
    private final ObservableList<ChartRow> tableData = FXCollections.observableArrayList();
    private XYChart.Data<Number, Number> selectedDataPoint = null; // Переменная для хранения индекса выбранной пользователем точки (null, если мышь вне графика) Храним ссылку на конкретный объект данных, который выбрал пользователь

    public ChartManager(LineChart<Number, Number> chart, Label infoLabel,
                        Circle trackerCircle, String yAxisName,
                        TableView<ChartRow> table, TableColumn<ChartRow, String> colTime,
                        TableColumn<ChartRow, String> colValue) {
        this.chart = chart;
        this.infoLabel = infoLabel;
        this.trackerCircle = trackerCircle;
        this.yAxisName = yAxisName;
        this.table = table;

        // Получаем оси напрямую из графика (Вариант 2 из прошлого ответа)
        this.xAxis = (NumberAxis) chart.getXAxis();
        this.yAxis = (NumberAxis) chart.getYAxis();

        colTime.setCellValueFactory(data -> data.getValue().timeProperty());

        colValue.setCellValueFactory(data -> data.getValue().valueProperty());


        table.setItems(tableData);

        initChart();
    }

    private void initChart() {
        // 1. Жестко отключаем анимации
        chart.setAnimated(false);
        xAxis.setAnimated(false);
        yAxis.setAnimated(false);

        // 2. Привязываем серию данных и настраиваем названия
        xAxis.setLabel(X_AXIS_NAME);
        yAxis.setLabel(yAxisName);
        chart.setLegendVisible(false);
        chart.getData().add(series);

        // Задаем размеры таблиц
        table.prefHeightProperty().bind(chart.heightProperty().multiply(0.85));
        table.maxHeightProperty().bind(chart.heightProperty().multiply(0.85));

        // Убирает пустую колонку справа, заставляя основные колонки занять всё доступное место
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);


        // 3. Заполняем стартовыми нулевыми точками
        double time = TIME;
        for (int i = 0; i < MAX_POINTS; i++) {
            series.getData().add(new XYChart.Data<>(time, 0.0));
            time += TIME_STEP;
        }

        // 4. Настраиваем слежение мыши
        Platform.runLater(() -> {
            plotBackground = chart.lookup(".chart-plot-background");
            if (plotBackground != null) {
                plotBackground.setOnMouseMoved(mouseEvent -> {
                    double mouseX = mouseEvent.getX();
                    double valueAtMouseX = xAxis.getValueForDisplay(mouseX).doubleValue();

                    ObservableList<XYChart.Data<Number, Number>> dataList = series.getData();
                    if (dataList.isEmpty()) {
                        hideTracker();
                        return;
                    }

                    // --- БИНАРНЫЙ ПОИСК БЛИЖАЙШЕЙ ТОЧКИ ---
                    int low = 0;
                    int high = dataList.size() - 1;
                    int closestIndex = 0;
                    double minDistance = Double.MAX_VALUE;

                    while (low <= high) {
                        int mid = (low + high) >>> 1;
                        XYChart.Data<Number, Number> midData = dataList.get(mid);
                        double pointX = midData.getXValue().doubleValue();
                        double distance = Math.abs(pointX - valueAtMouseX);

                        // Запоминаем индекс, если нашли точку еще ближе
                        if (distance < minDistance) {
                            minDistance = distance;
                            closestIndex = mid;
                        }

                        // Двигаем указатели в зависимости от того, где находится курсор
                        if (pointX < valueAtMouseX) {
                            low = mid + 1;
                        } else if (pointX > valueAtMouseX) {
                            high = mid - 1;
                        } else {
                            // Идеальное совпадение координат
                            closestIndex = mid;
                            break;
                        }
                    }

                    // Извлекаем финальную ближайшую точку по найденному индексу
                    XYChart.Data<Number, Number> closestData = dataList.get(closestIndex);

                    // Проверяем ограничение на радиус чувствительности (0.5 деления оси)
                    if (minDistance < 0.5) {
                        selectedDataPoint = closestData;
                        updateTrackerPosition();
                    } else {
                        hideTracker();
                    }
                });

                plotBackground.setOnMouseExited(e -> hideTracker());
            }
        });
    }

    // Единственный публичный метод для добавления новой точки (из таймера или Arduino)
    public void addValue(double newValue) {
        // Сдвигаем время X назад
        for (XYChart.Data<Number, Number> data : series.getData()) {
            data.setXValue(data.getXValue().doubleValue() - TIME_STEP);
        }

        // Добавляем новую точку в настоящий момент времени
        XYChart.Data<Number, Number> newPoint = new XYChart.Data<>(0.0, newValue);
        series.getData().add(newPoint);

        // Контролируем размер очереди
        while (series.getData().size() > MAX_POINTS) {
            XYChart.Data<Number, Number> removedData = series.getData().removeFirst();
            if (selectedDataPoint == removedData) {
                hideTracker();
            }
        }

        // ОБНОВЛЕНИЕ ТАБЛИЦЫ: добавляем свежую точку в НАЧАЛО таблицы (индекс 0), чтобы она была сверху
        tableData.addFirst(new ChartRow(newPoint));

        // Ограничиваем таблицу ровно 10 строчками
        while (tableData.size() > MAX_ROWS) {
            tableData.removeLast();
        }

        // 4. МАГИЯ: Заставляем все строки таблицы пересчитать свое время (оно уплывает в минус!)
        for (ChartRow row : tableData) {
            row.updateProperties();
        }

        // Если точка выбрана мышкой — плавно двигаем прицел по горизонтали и вертикали
        if (selectedDataPoint != null) {
                updateTrackerPosition();
        }

        // 4. Перерасчитываем границы оси Y под текущие 30 элементов
        //updateYAxisBounds();
    }

    /**
     * Динамически подстраивает нижнюю и верхнюю границы оси Y
     * на основе минимального и максимального значений из последних 30 точек.
     */
    private void updateYAxisBounds() {
        if (series.getData().isEmpty()){
            return;
        }

        double minVal = Double.MAX_VALUE;
        double maxVal = -Double.MAX_VALUE;

        // Поиск min/max значений в текущем списке (до 30 элементов)
        for (XYChart.Data<Number, Number> data : series.getData()) {
            double val = data.getYValue().doubleValue();
            if (val < minVal) minVal = val;
            if (val > maxVal) maxVal = val;
        }

        double delta = maxVal - minVal;

        // Защита от случая, когда все значения одинаковы (прямая линия)
        if (delta == 0) {
            delta = Math.abs(maxVal) > 0 ? Math.abs(maxVal) * 0.1 : 1.0;
        }

        // Добавляем 10% отступ сверху и снизу для наглядности
        double padding = delta * 0.10;
        // Округляем границы до целых чисел
        int lower = (int) Math.floor(Math.max(0, minVal - padding));
        int upper = (int) Math.ceil(maxVal + padding);

        // Отключаем стандартный авто-скейлинг и задаем точные границы
        yAxis.setAutoRanging(false);
        yAxis.setLowerBound(lower);
        yAxis.setUpperBound(upper);

        // Шаг оси делаем целым числом (минимум 1)
        int tickUnit = Math.max(1, (upper - lower) / 5);
        yAxis.setTickUnit(tickUnit);
    }

    private void updateTrackerPosition() {
        if (selectedDataPoint == null || !series.getData().contains(selectedDataPoint)) {
            hideTracker();
            return;
        }

        if (plotBackground == null) {
            plotBackground = chart.lookup(".chart-plot-background");
            if (plotBackground == null) return;
        }

        double xVal = selectedDataPoint.getXValue().doubleValue();
        double yVal = selectedDataPoint.getYValue().doubleValue();

        double displayX = xAxis.getDisplayPosition(xVal);
        double displayY = yAxis.getDisplayPosition(yVal);

        javafx.geometry.Point2D localCoords = trackerCircle.getParent().sceneToLocal(
                plotBackground.localToScene(displayX, displayY)
        );

        double radiusCorrection = trackerCircle.getRadius();
        trackerCircle.setTranslateX(localCoords.getX() - radiusCorrection);
        trackerCircle.setTranslateY(localCoords.getY() - radiusCorrection);
        trackerCircle.setVisible(true);

        infoLabel.setText(String.format("Время: %.1f с\nЗначение: %.1f", xVal, yVal));

        // ======= СИНХРОНИЗАЦИЯ: ВЫДЕЛЕНИЕ СТРОКИ В ТАБЛИЦЕ =======
        ChartRow rowToSelect = null;
        for (ChartRow row : tableData) {
            if (row.getDataPoint() == selectedDataPoint) {
                rowToSelect = row;
                break;
            }
        }

        if (rowToSelect != null) {
            table.getSelectionModel().select(rowToSelect); // Выделяем строку цветом
            table.scrollTo(rowToSelect);                  // Автоматически скроллим таблицу к этой строке
        } else {
            table.getSelectionModel().clearSelection();     // Снимаем выделение, если точка уплыла дальше 10-й позиции
        }
    }

    private void hideTracker() {
        selectedDataPoint = null;
        trackerCircle.setVisible(false);
        table.getSelectionModel().clearSelection();
        infoLabel.setText("Наведите мышь на график...");
    }

    /**
     * Полностью очищает данные графика, таблицы, сбрасывает отрисованную линию и скрывает маркер.
     */
    public void clear() {
        // 1. Очищаем списки точек и таблицы
        series.getData().clear();
        tableData.clear();
        hideTracker();

        // 2. Пересоздаем привязку серии, чтобы принудительно стереть остаточную линию
        chart.getData().clear();
        chart.getData().add(series);

        // 3. Сбрасываем шкалу осей к начальным значениям
        yAxis.setAutoRanging(false);
        yAxis.setLowerBound(0);
        yAxis.setUpperBound(30);
        yAxis.setTickUnit(20);
    }

    public ObservableList<ChartRow> getTableData() {
        return tableData;
    }
}

