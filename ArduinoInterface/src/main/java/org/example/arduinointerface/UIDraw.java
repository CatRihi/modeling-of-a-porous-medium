package org.example.arduinointerface;

import com.fazecast.jSerialComm.SerialPort;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.SnapshotParameters;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Scanner;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

public class UIDraw {

    // ================= ВКЛАДКА 1: МОНИТОРИНГ СТЕНДА =================
    @FXML private LineChart<Number, Number> chartOneSpeed;
    @FXML private Label labelOneSpeed;
    @FXML private Circle circleOneSpeed;
    private ChartManager chartManagerOneSpeed;
    @FXML private TableView<ChartRow> tableOneSpeed;
    @FXML private TableColumn<ChartRow, String> colValueOneS;
    @FXML private TableColumn<ChartRow, String> colTimeOneS;

    @FXML private LineChart<Number, Number> chartTwoSpeed;
    @FXML private Label labelTwoSpeed;
    @FXML private Circle circleTwoSpeed;
    private ChartManager chartManagerTwoSpeed;
    @FXML private TableView<ChartRow> tableTwoSpeed;
    @FXML private TableColumn<ChartRow, String> colValueTwoS;
    @FXML private TableColumn<ChartRow, String> colTimeTwoS;

    @FXML private LineChart<Number, Number> chartOnePressure;
    @FXML private Label labelOnePressure;
    @FXML private Circle circleOnePressure;
    private ChartManager chartManagerOnePressure;
    @FXML private TableView<ChartRow> tableOnePressure;
    @FXML private TableColumn<ChartRow, String> colValueOneP;
    @FXML private TableColumn<ChartRow, String> colTimeOneP;

    @FXML private LineChart<Number, Number> chartTwoPressure;
    @FXML private Label labelTwoPressure;
    @FXML private Circle circleTwoPressure;
    private ChartManager chartManagerTwoPressure;
    @FXML private TableView<ChartRow> tableTwoPressure;
    @FXML private TableColumn<ChartRow, String> colValueTwoP;
    @FXML private TableColumn<ChartRow, String> colTimeTwoP;

    @FXML private ComboBox<String> portComboBox;
    @FXML private Button refreshPortsButton;
    @FXML private Button connectButton;
    @FXML private Button clearButton;
    @FXML private Button saveChartsButton;
    @FXML private Button saveTablesButton;
    @FXML private Label statusLabel;

    @FXML private Slider pumpSlider;
    @FXML private Label pumpPowerLabel;

    // ================= ВКЛАДКА 2: МАТЕМАТИЧЕСКАЯ МОДЕЛЬ =================
    @FXML private TextField inputQ;
    @FXML private TextField inputP1;
    @FXML private TextField inputP2;
    @FXML private TextField inputMu;
    @FXML private TextField inputEpsilon;
    @FXML private TextField inputK;
    @FXML private TextField inputKa;
    @FXML private TextField inputDeff;
    @FXML private TextField inputC0;

    @FXML private TextField inputH;
    @FXML private TextField inputTau;
    @FXML private TextField inputInjectionTime;
    @FXML private TextField inputTotalTime;
    @FXML private CheckBox chkFocusPorous;

    @FXML private Button btnFetchSensors;
    @FXML private Button btnCalcK;
    @FXML private Button btnRunModel;
    @FXML private Button btnStepOnce;
    @FXML private Button btnSolveFull;
    @FXML private Button btnStartTransport;
    @FXML private Button btnResetTransport;

    @FXML private Label lblCalculatedK;
    @FXML private Label lblModelInfo;

    @FXML private LineChart<Number, Number> chartModelPressure;
    @FXML private NumberAxis axisPressureX;
    @FXML private NumberAxis axisPressureY;

    @FXML private LineChart<Number, Number> chartModelTransport;
    @FXML private NumberAxis axisTransportX;
    @FXML private NumberAxis axisTransportY;

    private final XYChart.Series<Number, Number> seriesPressureModel = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> seriesFreeC = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> seriesRetainedS = new XYChart.Series<>();

    private ModelParameters currentParams;
    private ModelSolver modelSolver;
    private Timeline transportTimeline;
    private boolean isTransportRunning = false;

    // Последние показания с датчиков Arduino
    private volatile double lastQ1_mls = 4.83;
    private volatile double lastQ2_mls = 4.83;
    private volatile double lastP1_kPa = 30.0;
    private volatile double lastP2_kPa = 15.0;

    private SequentialTransition currentToastAnimation;
    private SerialPort[] availablePorts;
    private SerialPort activeArduinoPort = null;

    /**
     * Загружает данные Эксперимента 1 (вода + инактивированные дрожжи, запись 15.07.14)
     */
    private void loadExperiment1YeastData() {
        double[] q1 = {
                0.0, 3.2, 1.2, 1.4, 2.8, 1.6, 1.5, 1.4, 1.5, 1.9,
                1.3, 1.5, 2.2, 1.9, 2.5, 1.6, 2.3, 2.2, 2.1, 2.3,
                4.5, 3.6, 5.5, 3.2, 5.3, 4.5, 3.0, 2.6, 2.6, 2.0, 1.7
        };
        double[] q2 = {
                9.2, 5.8, 5.6, 5.6, 5.4, 8.6, 6.4, 9.6, 7.4, 10.8,
                8.2, 10.5, 8.8, 11.8, 5.8, 5.7, 7.6, 10.8, 14.5, 10.4,
                10.3, 9.9, 14.6, 13.9, 14.4, 12.8, 11.2, 7.7, 7.7, 10.9, 8.7
        };
        double[] p1 = {
                7.0, 8.8, 9.8, 8.6, 8.5, 8.5, 8.5, 8.4, 8.5, 8.5,
                9.5, 8.2, 7.8, 7.9, 9.6, 10.8, 8.6, 7.6, 7.4, 7.6,
                9.7, 10.1, 8.9, 7.5, 7.3, 9.1, 9.4, 8.4, 8.4, 7.9, 6.4
        };
        double[] p2 = {
                8.2, 6.4, 8.2, 5.8, 6.4, 8.2, 9.4, 9.8, 6.8, 6.2,
                9.6, 7.6, 9.6, 9.8, 5.8, 5.6, 6.8, 3.8, 4.2, 6.2,
                7.5, 7.7, 5.7, 1.2, 1.9, 5.5, 7.8, 7.8, 7.7, 6.8, 7.3
        };

        for (int i = 0; i < q1.length; i++) {
            chartManagerOneSpeed.addValue(q1[i]);
            chartManagerTwoSpeed.addValue(q2[i]);
            chartManagerOnePressure.addValue(p1[i]);
            chartManagerTwoPressure.addValue(p2[i]);
        }
        lastQ1_mls = 2.2;
        lastQ2_mls = 6.0;
        lastP1_kPa = 9.4;
        lastP2_kPa = 8.3;
    }

    /**
     * Загружает данные Эксперимента 2 (пропиленгликоль + ПЭТ-глиттер, запись 15.57.04)
     */
    private void loadExperiment2GlitterData() {
        double[] q1 = {
                0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.8, 10.5,
                18.2, 20.0, 0.0, 0.0, 9.5, 0.0, 0.0, 2.5, 5.8, 0.5,
                0.9, 3.4, 1.1, 0.2, 0.0, 1.5, 5.1, 0.4, 8.5, 10.7, 10.3
        };
        double[] q2 = {
                0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 3.5, 12.0, 17.5, 19.5,
                21.8, 0.0, 38.5, 10.5, 41.0, 36.5, 32.5, 17.5, 18.5, 32.5,
                33.2, 9.7, 5.1, 28.6, 42.5, 34.0, 45.5, 18.7, 24.8, 27.7, 26.4
        };
        double[] p1 = {
                0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 8.8, 8.9, 9.5, 9.4,
                9.1, 6.2, 6.2, 9.9, 9.4, 6.8, 7.1, 7.3, 7.2, 8.5,
                9.8, 7.2, 6.8, 7.9, 10.0, 7.7, 8.9, 9.3, 8.7, 8.6, 2.7
        };
        double[] p2 = {
                0.0, 0.0, 0.0, 0.0, 0.0, 4.2, 4.2, 8.2, 5.0, 7.6,
                10.2, 4.2, 0.0, 6.5, 10.2, 7.2, 9.5, 8.8, 13.5, 8.0,
                7.8, 2.4, 1.2, 9.8, 14.0, 6.3, 10.2, 4.5, 9.7, 14.2, 1.1
        };

        for (int i = 0; i < q1.length; i++) {
            chartManagerOneSpeed.addValue(q1[i]);
            chartManagerTwoSpeed.addValue(q2[i]);
            chartManagerOnePressure.addValue(p1[i]);
            chartManagerTwoPressure.addValue(p2[i]);
        }
        lastQ1_mls = 8.5;
        lastQ2_mls = 8.5;
        lastP1_kPa = 9.3;
        lastP2_kPa = 4.8;
    }

    @FXML
    public void initialize() {
        // 1. Инициализация вкладки стенда
        chartManagerOneSpeed = new ChartManager(chartOneSpeed, labelOneSpeed, circleOneSpeed, "мл/с", tableOneSpeed, colTimeOneS, colValueOneS);
        chartManagerTwoSpeed = new ChartManager(chartTwoSpeed, labelTwoSpeed, circleTwoSpeed, "мл/с", tableTwoSpeed, colTimeTwoS, colValueTwoS);
        chartManagerOnePressure = new ChartManager(chartOnePressure, labelOnePressure, circleOnePressure, "кПа", tableOnePressure, colTimeOneP, colValueOneP);
        chartManagerTwoPressure = new ChartManager(chartTwoPressure, labelTwoPressure, circleTwoPressure, "кПа", tableTwoPressure, colTimeTwoP, colValueTwoP);

        updatePortList();

        refreshPortsButton.setOnAction(e -> {
            updatePortList();
            showNotification("Список портов обновлен", false);
        });
        connectButton.setOnAction(e -> handleConnection());
        clearButton.setOnAction(e -> clearAllChart());
        saveChartsButton.setOnAction(e -> exportChartsToPng());
        saveTablesButton.setOnAction(e -> exportTablesToCsv());

        // Обработка ползунка мощности помпы
        if (pumpSlider != null && pumpPowerLabel != null) {
            pumpSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
                int percent = newVal.intValue();
                pumpPowerLabel.setText(percent + "%");
            });

            pumpSlider.setOnMouseReleased(e -> applyPumpPower((int) Math.round(pumpSlider.getValue())));

            pumpSlider.valueChangingProperty().addListener((obs, wasChanging, isChanging) -> {
                if (!isChanging) {
                    applyPumpPower((int) Math.round(pumpSlider.getValue()));
                }
            });
        }

        // 2. Инициализация вкладки математической модели
        initModelTab();
    }

    // ================= ЛОГИКА ВКЛАДКИ 2 (МАТЕМАТИЧЕСКАЯ МОДЕЛЬ) =================
    private void initModelTab() {
        seriesPressureModel.setName("Давление p(z)");
        chartModelPressure.getData().add(seriesPressureModel);
        chartModelPressure.setCreateSymbols(false);

        seriesFreeC.setName("Свободные частицы C(z)");
        seriesRetainedS.setName("Удержанные в порах S(z)");
        chartModelTransport.getData().addAll(seriesFreeC, seriesRetainedS);
        chartModelTransport.setCreateSymbols(false);
        chartModelTransport.setLegendVisible(true);

        rebuildSolverFromInputs();
        updateAxisZoom();
        runPressureCalculation();
        updateTransportChart();

        chkFocusPorous.setOnAction(e -> {
            updateAxisZoom();
            runPressureCalculation();
        });

        // Подстановка Q1, P1, P2 с датчиков Arduino и автоматический расчет K
        btnFetchSensors.setOnAction(e -> fetchSensorsAndCalculateK());

        // Расчет проницаемости K по вручную введенным Q, P1, P2 и вязкости mu
        if (btnCalcK != null) {
            btnCalcK.setOnAction(e -> calculateKFromInputs(true));
        }

        btnRunModel.setOnAction(e -> {
            rebuildSolverFromInputs();
            updateAxisZoom();
            runPressureCalculation();
            showNotification("Профиль давления p(z) пересчитан", false);
        });

        btnStepOnce.setOnAction(e -> performSingleStep());
        btnSolveFull.setOnAction(e -> performFullSolution());
        btnStartTransport.setOnAction(e -> toggleTransportSimulation());
        btnResetTransport.setOnAction(e -> resetTransportSimulation());
    }

    /**
     * Подставляет последние показания Q1, P1, P2 с датчиков Arduino в поля ввода
     * и автоматически вычисляет проницаемость K по закону Дарси.
     */
    private void fetchSensorsAndCalculateK() {
        inputQ.setText(String.format(Locale.US, "%.2f", lastQ1_mls));
        inputP1.setText(String.format(Locale.US, "%.2f", lastP1_kPa));
        inputP2.setText(String.format(Locale.US, "%.2f", lastP2_kPa));

        if (calculateKFromInputs(false)) {
            showNotification("Данные с датчиков загружены, K рассчитан", false);
        }
    }

    /**
     * Рассчитывает коэффициент проницаемости K по закону Дарси
     * на основе текущих значений Q, P1, P2 и динамической вязкости mu в полях ввода.
     */
    private boolean calculateKFromInputs(boolean showToast) {
        ModelParameters def = ModelParameters.createDefault();
        double Q_mls = parseDoubleSafe(inputQ.getText(), 0.0);
        double p1_kPa = parseDoubleSafe(inputP1.getText(), lastP1_kPa);
        double p2_kPa = parseDoubleSafe(inputP2.getText(), lastP2_kPa);
        double muVal = Math.max(1e-6, parseDoubleSafe(inputMu.getText(), def.Mu()));

        if (Q_mls <= 0.0) {
            showNotification("Расход Q должен быть больше 0 для расчета K", true);
            return false;
        }

        double deltaP_kPa = p1_kPa - p2_kPa;
        if (deltaP_kPa <= 0.0) {
            showNotification("Давление P1 должно быть больше P2 (ΔP > 0)", true);
            return false;
        }

        double Q_m3s = Q_mls * 1.0e-6;
        double deltaP_Pa = deltaP_kPa * 1000.0;
        double Lp = def.Z2() - def.Z1();

        double calcK = ModelSolver.calculateKFromExperiment(Q_m3s, deltaP_Pa, Lp, def.R(), muVal);

        inputK.setText(String.format(Locale.US, "%.3e", calcK));
        lblCalculatedK.setText(String.format(Locale.US,
                "Расчетный K: %.3e м² (ΔP = %.2f кПа)", calcK, deltaP_kPa));

        rebuildSolverFromInputs();
        updateAxisZoom();
        runPressureCalculation();

        if (showToast) {
            showNotification("Проницаемость K пересчитана по P1 и P2", false);
        }
        return true;
    }

    private void updateAxisZoom() {

        double z1 = currentParams.Z1();
        double z2 = currentParams.Z2();

        axisTransportX.setAutoRanging(false);
        axisTransportX.setLowerBound(z1);
        axisTransportX.setUpperBound(z2);
        axisTransportX.setTickUnit((z2 - z1) / 10.0);

        axisPressureX.setAutoRanging(false);
        if (chkFocusPorous.isSelected()) {
            double margin = 0.005;
            axisPressureX.setLowerBound(Math.max(0.0, z1 - margin));
            axisPressureX.setUpperBound(Math.min(currentParams.L(), z2 + margin));
            axisPressureX.setTickUnit(0.002);
        } else {
            axisPressureX.setLowerBound(0.0);
            axisPressureX.setUpperBound(currentParams.L());
            axisPressureX.setTickUnit(0.01);
        }

    }

    private void rebuildSolverFromInputs() {
        ModelParameters def = ModelParameters.createDefault();

        double eps = parseDoubleSafe(inputEpsilon.getText(), def.Epsilon());
        double kVal = parseDoubleSafe(inputK.getText(), def.K());
        double muVal = parseDoubleSafe(inputMu.getText(), def.Mu());
        double kaVal = parseDoubleSafe(inputKa.getText(), def.ka());
        double deffVal = parseDoubleSafe(inputDeff.getText(), def.Deff());
        double c0Val = parseDoubleSafe(inputC0.getText(), def.C0());
        double hVal = parseDoubleSafe(inputH.getText(), 0.0002);
        double tauVal = parseDoubleSafe(inputTau.getText(), 0.05);
        double pOut_kPa = parseDoubleSafe(inputP2.getText(), lastP2_kPa);

        // Защита от нефизичных значений
        eps = Math.max(0.01, Math.min(1.0, eps));
        kVal = Math.max(1e-16, kVal);
        muVal = Math.max(1e-6, muVal);
        kaVal = Math.max(0.0, kaVal);
        deffVal = Math.max(0.0, deffVal);
        c0Val = Math.max(0.0, c0Val);
        hVal = Math.max(0.00005, Math.min(0.005, hVal));
        tauVal = Math.max(0.0001, Math.min(5.0, tauVal));
        double pOut_Pa = pOut_kPa * 1000.0;

        currentParams = new ModelParameters(
                def.R(), def.L(), def.Z1(), def.Z2(),
                hVal, tauVal, eps, kVal, muVal, deffVal, kaVal, c0Val, pOut_Pa
        );
        modelSolver = new ModelSolver(currentParams);
        updateModelInfoLabel();
    }

    /**
     * Выполняет ровно один шаг по времени (+tau) с учетом заданного времени подачи агента
     */
    private void performSingleStep() {
        if (isTransportRunning) {
            toggleTransportSimulation();
        }
        if (modelSolver.getCurrentTime() == 0.0) {
            rebuildSolverFromInputs();
            updateAxisZoom();
            runPressureCalculation();
        }

        double Q_m3s = parseDoubleSafe(inputQ.getText(), 4.83) * 1.0e-6;
        double injectTime = parseDoubleSafe(inputInjectionTime.getText(), 3.0);
        boolean inject = modelSolver.getCurrentTime() < injectTime - 1e-9;

        modelSolver.stepTransport(Q_m3s, inject);
        updateTransportChart();
        updateModelInfoLabel();
    }

    /**
     * Мгновенно рассчитывает все решение целиком от t = 0 до T с учетом времени подачи агента
     */
    private void performFullSolution() {
        if (isTransportRunning) {
            toggleTransportSimulation();
        }
        rebuildSolverFromInputs();
        updateAxisZoom();
        runPressureCalculation();

        double Q_m3s = parseDoubleSafe(inputQ.getText(), 4.83) * 1.0e-6;
        double totalT = parseDoubleSafe(inputTotalTime.getText(), 5.0);
        double injectTime = parseDoubleSafe(inputInjectionTime.getText(), 3.0);

        modelSolver.solveFullTransport(Q_m3s, totalT, injectTime);
        updateTransportChart();
        updateModelInfoLabel();
        showNotification(String.format(Locale.US, "Расчет завершен (t = %.2f с)", modelSolver.getCurrentTime()), false);
    }

    private void runPressureCalculation() {
        double Q_m3s = parseDoubleSafe(inputQ.getText(), 4.83) * 1.0e-6;
        modelSolver.calculatePressure(Q_m3s);

        double[] zGrid = modelSolver.getZGridTotal();
        double[] pGrid = modelSolver.getPressure();

        double minZ = axisPressureX.getLowerBound();
        double maxZ = axisPressureX.getUpperBound();

        seriesPressureModel.getData().clear();
        for (int i = 0; i < modelSolver.getN_total(); i++) {
            if (zGrid[i] >= minZ - 1e-6 && zGrid[i] <= maxZ + 1e-6) {
                seriesPressureModel.getData().add(new XYChart.Data<>(zGrid[i], pGrid[i] / 1000.0));
            }
        }
        updateModelInfoLabel();
    }

    private void toggleTransportSimulation() {
        if (isTransportRunning) {
            if (transportTimeline != null) transportTimeline.stop();
            isTransportRunning = false;
            btnStartTransport.setText("Запустить перенос");
            return;
        }

        if (modelSolver.getCurrentTime() == 0.0) {
            rebuildSolverFromInputs();
            updateAxisZoom();
            runPressureCalculation();
        }

        double Q_m3s = parseDoubleSafe(inputQ.getText(), 4.83) * 1.0e-6;
        double totalT = parseDoubleSafe(inputTotalTime.getText(), 5.0);
        double injectTime = parseDoubleSafe(inputInjectionTime.getText(), 3.0);

        transportTimeline = new Timeline(new KeyFrame(Duration.millis(50), e -> {
            if (modelSolver.getCurrentTime() >= totalT - 1e-9) {
                transportTimeline.stop();
                isTransportRunning = false;
                btnStartTransport.setText("Запустить перенос");
                return;
            }
            boolean inject = modelSolver.getCurrentTime() < injectTime - 1e-9;
            modelSolver.stepTransport(Q_m3s, inject);
            updateTransportChart();
            updateModelInfoLabel();
        }));
        transportTimeline.setCycleCount(Timeline.INDEFINITE);
        transportTimeline.play();

        isTransportRunning = true;
        btnStartTransport.setText("Пауза");
    }

    private void resetTransportSimulation() {
        if (transportTimeline != null) transportTimeline.stop();
        isTransportRunning = false;
        btnStartTransport.setText("Запустить перенос");

        rebuildSolverFromInputs();
        updateAxisZoom();
        runPressureCalculation();
        modelSolver.resetTransport();
        updateTransportChart();
        updateModelInfoLabel();
    }

    private void updateTransportChart() {
        double[] zPorous = modelSolver.getZGridPorous();
        double[] cArr = modelSolver.getC();
        double[] sArr = modelSolver.getS();

        seriesFreeC.getData().clear();
        seriesRetainedS.getData().clear();

        double maxVal = Math.max(10.0, currentParams.C0());
        for (int i = 0; i < modelSolver.getN_porous(); i++) {
            double cVal = Double.isFinite(cArr[i]) ? cArr[i] : 0.0;
            double sVal = Double.isFinite(sArr[i]) ? sArr[i] : 0.0;

            seriesFreeC.getData().add(new XYChart.Data<>(zPorous[i], cVal));
            seriesRetainedS.getData().add(new XYChart.Data<>(zPorous[i], sVal));

            if (cVal > maxVal) maxVal = cVal;
            if (sVal > maxVal) maxVal = sVal;
        }

        double upper = Math.ceil(maxVal * 1.10);
        double tick = Math.max(1.0, Math.ceil(upper / 5.0));

        axisTransportY.setAutoRanging(false);
        axisTransportY.setLowerBound(0.0);
        axisTransportY.setUpperBound(upper);
        axisTransportY.setTickUnit(tick);
    }

    private void updateModelInfoLabel() {
        if (lblModelInfo != null && modelSolver != null) {
            double pIn_kPa = modelSolver.getPressure()[0] / 1000.0;
            double Q_m3s = parseDoubleSafe(inputQ.getText(), 4.83) * 1.0e-6;
            double re = modelSolver.calculateReynolds(Q_m3s, 1000.0);
            lblModelInfo.setText(String.format(Locale.US,
                    "t = %.3f с | p(0) = %.2f кПа | Re = %.1f | Узлов: %d (h = %.4f м, τ = %.4f с)",
                    modelSolver.getCurrentTime(),
                    pIn_kPa,
                    re,
                    modelSolver.getN_porous(),
                    currentParams.h(),
                    currentParams.tau()));
        }
    }

    /**
     * Отправляет текстовую команду в Arduino по Serial-порту
     */
    private void sendSerialCommand(String command) {
        if (activeArduinoPort != null && activeArduinoPort.isOpen()) {
            try {
                byte[] bytes = (command + "\n").getBytes(StandardCharsets.UTF_8);
                activeArduinoPort.writeBytes(bytes, bytes.length);
            } catch (Exception e) {
                showNotification("Ошибка отправки команды: " + e.getMessage(), true);
            }
        }
    }

    /**
     * Переводит процент 0-100% в ШИМ 0-255 и отправляет команду S<PWM>
     */
    private void applyPumpPower(int percent) {
        int pwm = (int) Math.round(percent * 2.55);
        pwm = Math.max(0, Math.min(255, pwm));
        sendSerialCommand("S" + pwm);
    }

    // ================= ЭКСПОРТ ГРАФИКОВ (PNG) И ТАБЛИЦ (CSV) =================

    private void exportTablesToCsv() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить данные таблиц в CSV");
        fileChooser.setInitialFileName("experiment_data.csv");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV файлы (*.csv)", "*.csv"));

        File file = fileChooser.showSaveDialog(saveTablesButton.getScene().getWindow());
        if (file == null) return;

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write('\ufeff');
            writer.println("Время (с);Расход 1 (мл/с);Расход 2 (мл/с);Давление 1 (кПа);Давление 2 (кПа)");

            ObservableList<ChartRow> rowsQ1 = chartManagerOneSpeed.getTableData();
            ObservableList<ChartRow> rowsQ2 = chartManagerTwoSpeed.getTableData();
            ObservableList<ChartRow> rowsP1 = chartManagerOnePressure.getTableData();
            ObservableList<ChartRow> rowsP2 = chartManagerTwoPressure.getTableData();

            int count = Math.min(Math.min(rowsQ1.size(), rowsQ2.size()), Math.min(rowsP1.size(), rowsP2.size()));
            for (int i = 0; i < count; i++) {
                writer.printf("%s;%s;%s;%s;%s%n",
                        rowsQ1.get(i).getTime(),
                        rowsQ1.get(i).getValue(),
                        rowsQ2.get(i).getValue(),
                        rowsP1.get(i).getValue(),
                        rowsP2.get(i).getValue());
            }
            showNotification("Таблицы сохранены: " + file.getName(), false);
        } catch (IOException ex) {
            showNotification("Ошибка сохранения CSV: " + ex.getMessage(), true);
        }
    }

    private void exportChartsToPng() {
        DirectoryChooser dirChooser = new DirectoryChooser();
        dirChooser.setTitle("Выберите папку для сохранения графиков (PNG)");
        File dir = dirChooser.showDialog(saveChartsButton.getScene().getWindow());
        if (dir == null) return;
        try {
            saveNodeSnapshotAsPng(chartOneSpeed, new File(dir, "chart_speed_1.png"));
            saveNodeSnapshotAsPng(chartTwoSpeed, new File(dir, "chart_speed_2.png"));
            saveNodeSnapshotAsPng(chartOnePressure, new File(dir, "chart_pressure_1.png"));
            saveNodeSnapshotAsPng(chartTwoPressure, new File(dir, "chart_pressure_2.png"));
            saveNodeSnapshotAsPng(chartModelPressure, new File(dir, "model_pressure.png"));
            saveNodeSnapshotAsPng(chartModelTransport, new File(dir, "model_transport.png"));
            showNotification("Графики сохранены в папку: " + dir.getName(), false);
        } catch (Exception ex) {
            showNotification("Ошибка сохранения PNG: " + ex.getMessage(), true);
        }
    }

    private void saveNodeSnapshotAsPng(LineChart<Number, Number> chart, File file) throws IOException {
        SnapshotParameters params = new SnapshotParameters();
        params.setTransform(javafx.scene.transform.Transform.scale(2.0, 2.0));
        WritableImage image = chart.snapshot(params, null);
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        if (width <= 0 || height <= 0) return;

        PixelReader reader = image.getPixelReader();
        ByteArrayOutputStream raw = new ByteArrayOutputStream((width * 4 + 1) * height);
        for (int y = 0; y < height; y++) {
            raw.write(0);
            for (int x = 0; x < width; x++) {
                int argb = reader.getArgb(x, y);
                raw.write((argb >> 16) & 0xFF);
                raw.write((argb >> 8) & 0xFF);
                raw.write(argb & 0xFF);
                raw.write((argb >> 24) & 0xFF);
            }
        }

        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            out.write(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});

            ByteArrayOutputStream ihdr = new ByteArrayOutputStream(13);
            DataOutputStream ihdrData = new DataOutputStream(ihdr);
            ihdrData.writeInt(width);
            ihdrData.writeInt(height);
            ihdrData.writeByte(8);
            ihdrData.writeByte(6);
            ihdrData.writeByte(0);
            ihdrData.writeByte(0);
            ihdrData.writeByte(0);
            writePngChunk(out, "IHDR", ihdr.toByteArray());

            Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION);
            deflater.setInput(raw.toByteArray());
            deflater.finish();
            ByteArrayOutputStream compressed = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            while (!deflater.finished()) {
                int len = deflater.deflate(buf);
                compressed.write(buf, 0, len);
            }
            deflater.end();

            writePngChunk(out, "IDAT", compressed.toByteArray());
            writePngChunk(out, "IEND", new byte[0]);
        }
    }

    private void writePngChunk(DataOutputStream out, String type, byte[] data) throws IOException {
        out.writeInt(data.length);
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        out.write(typeBytes);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        out.writeInt((int) crc.getValue());
    }

    // ================= РАБОТА С ПОРТАМИ ARDUINO (ВКЛАДКА 1) =================

    private double parseDoubleSafe(String text, double fallback) {
        if (text == null || text.trim().isEmpty()) return fallback;
        try {
            return Double.parseDouble(text.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void clearAllChart() {
        if (chartManagerOneSpeed != null) chartManagerOneSpeed.clear();
        if (chartManagerTwoSpeed != null) chartManagerTwoSpeed.clear();
        if (chartManagerOnePressure != null) chartManagerOnePressure.clear();
        if (chartManagerTwoPressure != null) chartManagerTwoPressure.clear();
        showNotification("Графики очищены", false);
    }

    private void updatePortList() {
        portComboBox.getItems().clear();
        availablePorts = SerialPort.getCommPorts();

        if (availablePorts.length == 0) {
            portComboBox.setPromptText("Устройства не найдены");
            return;
        }

        for (SerialPort port : availablePorts) {
            String displayName = port.getSystemPortName() + " (" + port.getDescriptivePortName() + ")";
            portComboBox.getItems().add(displayName);
        }

        if (!portComboBox.getItems().isEmpty()) {
            int defaultIdx = Math.max(0, portComboBox.getItems().size() - 1);
            portComboBox.getSelectionModel().select(defaultIdx);
        }
    }

    private void handleConnection() {
        if (activeArduinoPort != null && activeArduinoPort.isOpen()) {
            activeArduinoPort.closePort();
            connectButton.setText("Подключить");
            portComboBox.setDisable(false);
            refreshPortsButton.setDisable(false);
            showNotification("Отключено от порта", false);
            return;
        }

        int selectedIndex = portComboBox.getSelectionModel().getSelectedIndex();
        if (selectedIndex < 0 || availablePorts == null || selectedIndex >= availablePorts.length) {
            showNotification("Выберите COM-порт из списка!", true);
            return;
        }

        activeArduinoPort = availablePorts[selectedIndex];

        Thread serialThread = new Thread(() -> {
            activeArduinoPort.setComPortParameters(9600, 8, 1, 0);
            activeArduinoPort.setComPortTimeouts(SerialPort.TIMEOUT_SCANNER, 0, 0);

            if (!activeArduinoPort.openPort()) {
                Platform.runLater(() -> showNotification("Ошибка! Не удалось открыть порт", true));
                return;
            }

            Platform.runLater(() -> {
                connectButton.setText("Отключить");
                portComboBox.setDisable(true);
                refreshPortsButton.setDisable(true);
            });

            showNotification("Подключено: " + activeArduinoPort.getSystemPortName(), false);

            try (Scanner scanner = new Scanner(activeArduinoPort.getInputStream())) {
                while (scanner.hasNextLine() && activeArduinoPort.isOpen()) {
                    String rawLine = scanner.nextLine();
                    try {
                        String[] tokens = rawLine.trim().split(",");
                        if (tokens.length == 4) {
                            double v1 = Double.parseDouble(tokens[0]);
                            double v2 = Double.parseDouble(tokens[1]);
                            double v3 = Double.parseDouble(tokens[2]);
                            double v4 = Double.parseDouble(tokens[3]);

                            lastQ1_mls = v1;
                            lastQ2_mls = v2;
                            lastP1_kPa = v3;
                            lastP2_kPa = v4;

                            Platform.runLater(() -> {
                                chartManagerOneSpeed.addValue(v1);
                                chartManagerTwoSpeed.addValue(v2);
                                chartManagerOnePressure.addValue(v3);
                                chartManagerTwoPressure.addValue(v4);
                            });
                        }
                    } catch (Exception ignored) {
                    }
                }
            } catch (Exception e) {
                showNotification("Ошибка чтения: " + e.getMessage(), true);
            }
        });

        serialThread.setDaemon(true);
        serialThread.start();
    }

    private void showNotification(String message, boolean isError) {
        Platform.runLater(() -> {
            if (currentToastAnimation != null) {
                currentToastAnimation.stop();
            }
            statusLabel.setText(message);
            statusLabel.getStyleClass().removeAll("toast-success", "toast-error");
            statusLabel.getStyleClass().add(isError ? "toast-error" : "toast-success");

            statusLabel.setOpacity(1.0);
            statusLabel.setVisible(true);
            statusLabel.setManaged(true);
            statusLabel.toFront();

            PauseTransition displayPause = new PauseTransition(Duration.seconds(2));
            FadeTransition fadeOut = new FadeTransition(Duration.seconds(1), statusLabel);
            fadeOut.setFromValue(1.0);
            fadeOut.setToValue(0.0);

            fadeOut.setOnFinished(e -> {
                statusLabel.setVisible(false);
                statusLabel.setManaged(false);
            });

            currentToastAnimation = new SequentialTransition(displayPause, fadeOut);
            currentToastAnimation.play();
        });
    }
}
