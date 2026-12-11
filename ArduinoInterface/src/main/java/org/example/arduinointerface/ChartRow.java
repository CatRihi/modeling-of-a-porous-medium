package org.example.arduinointerface;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.chart.XYChart;

public class ChartRow {
    // Храним прямую ссылку на точку графика, которой принадлежит эта строка
    private final XYChart.Data<Number, Number> dataPoint;

    // Свойства JavaFX для автоматического обновления ячеек таблицы на экране
    private final StringProperty timeProperty = new SimpleStringProperty();
    private final StringProperty valueProperty = new SimpleStringProperty();


    public ChartRow(XYChart.Data<Number, Number> dataPoint) {
        this.dataPoint = dataPoint;
        updateProperties(); // Заполняем начальные текстовые значения
    }

    // Метод пересчитывает актуальный текст на основе текущих X и Y координат точки графика
    public void updateProperties() {
        double t = dataPoint.getXValue().doubleValue();
        double v = dataPoint.getYValue().doubleValue();

        timeProperty.set(String.format("%.1f c", t));
        valueProperty.set(String.format("%.1f", v));
    }

    // Геттер для получения самой точки (понадобится для поиска при наведении мыши)
    public XYChart.Data<Number, Number> getDataPoint() {
        return dataPoint;
    }

    // Геттеры для свойств (обязательны для корректной работы таблицы)
    public StringProperty timeProperty() {
        return timeProperty;
    }

    public StringProperty valueProperty() {
        return valueProperty;
    }

    // Стандартные геттеры строк (для обратной совместимости)
    public String getTime() {
        return timeProperty.get();
    }

    public String getValue() {
        return valueProperty.get();
    }
}
