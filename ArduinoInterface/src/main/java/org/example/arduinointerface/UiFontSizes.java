package org.example.arduinointerface;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

final class UiFontSizes {
    // Размеры в пикселях. Меняйте нужные значения здесь.
    private static final int BASE = 42;        // Базовый шрифт элементов без отдельной настройки
    private static final int LABEL = 12;       // Обычные подписи, например названия параметров модели
    private static final int FIELD_LABEL = 12; // Подписи «Порт Arduino» и «Помпа» на панели стенда
    private static final int TEXT_FIELD = 12;  // Значения в полях ввода
    private static final int BUTTON = 12;      // Текст кнопок
    private static final int CHECK_BOX = 12;   // Текст рядом с флажками
    private static final int COMBO_BOX = 12;   // Текст в списке портов и его выпадающем меню
    private static final int TAB = 12;         // Названия вкладок

    private static final int CHART_TITLE = 0;     // Заголовки графиков
    private static final int X_AXIS_LABEL = 44;    // Названия горизонтальных осей, например «z (м)»
    private static final int Y_AXIS_LABEL = 44;    // Названия вертикальных осей, например «Давление p (кПа)»
    private static final int STAND_AXIS_TICK = 44; // Числа у делений на осях графиков стенда
    private static final int MODEL_AXIS_TICK = 44; // Числа у делений на осях графиков модели
    private static final int CHART_LEGEND = 44;    // Названия линий в легендах графиков

    private static final int TABLE_HEADER = 16; // Названия столбцов таблиц
    private static final int TABLE_CELL = 16;   // Значения в ячейках таблиц
    private static final int INFO_PANEL = 16;   // Подсказки при наведении на графики
    private static final int STATUS_TOAST = 18; // Всплывающие уведомления в правом верхнем углу

    private UiFontSizes() {
    }

    static String stylesheet() {
        String css = String.format(Locale.ROOT, """
                .root { -fx-font-size: %dpx; }
                .label { -fx-font-size: %dpx; }
                .field-label { -fx-font-size: %dpx; }
                .text-field { -fx-font-size: %dpx; }
                .button { -fx-font-size: %dpx; }
                .check-box { -fx-font-size: %dpx; }
                .combo-box, .combo-box > .list-cell, .combo-box-popup .list-cell { -fx-font-size: %dpx; }
                .tab-label { -fx-font-size: %dpx; }
                .chart-title { -fx-font-size: %dpx; }
                .axis:bottom .axis-label, .axis:top .axis-label { -fx-font-size: %dpx; }
                .axis:left .axis-label, .axis:right .axis-label { -fx-font-size: %dpx; }
                .axis { -fx-tick-label-font: %dpx "System"; }
                #chartModelPressure .axis, #chartModelTransport .axis { -fx-tick-label-font: %dpx "System"; }
                .chart-legend-item { -fx-font-size: %dpx; }
                .data-table .column-header .label { -fx-font-size: %dpx; }
                .data-table .table-cell { -fx-font-size: %dpx; }
                .info-panel { -fx-font-size: %dpx; }
                .status-toast { -fx-font-size: %dpx; }
                """, BASE, LABEL, FIELD_LABEL, TEXT_FIELD, BUTTON, CHECK_BOX, COMBO_BOX, TAB,
                CHART_TITLE, X_AXIS_LABEL, Y_AXIS_LABEL, STAND_AXIS_TICK, MODEL_AXIS_TICK, CHART_LEGEND,
                TABLE_HEADER, TABLE_CELL, INFO_PANEL, STATUS_TOAST);

        return "data:text/css;base64," + Base64.getEncoder().encodeToString(css.getBytes(StandardCharsets.UTF_8));
    }
}
