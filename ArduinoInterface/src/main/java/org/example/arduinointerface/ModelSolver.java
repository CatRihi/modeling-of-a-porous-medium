package org.example.arduinointerface;

public class ModelSolver {

    private final ModelParameters mp;

    private final double A;       // Площадь сечения трубки, м^2
    private final int N_total;   // Узлов по всей трубке (для давления)
    private final int N_porous;  // Узлов внутри пористой среды (для C и S)

    // Массивы для давления
    private final double[] zGridTotal;
    private final double[] pressure;

    // Массивы для переноса частиц в пористой среде [Z1, Z2]
    private final double[] zGridPorous;
    private double[] cOld;
    private double[] cNew;
    private double[] sOld;
    private double[] sNew;

    private double currentTime = 0.0;

    ModelSolver(ModelParameters mp) {
        this.mp = mp;
        A = mp.R() * mp.R() * Math.PI;
        // Сетка давления (по всей длине L)
        this.N_total = (int) Math.round(mp.L() / mp.h()) + 1;
        this.zGridTotal = new double[N_total];
        this.pressure = new double[N_total];
        for (int i = 0; i < N_total; i++) {
            zGridTotal[i] = i * mp.h();
        }

        // Сетка концентрации (строго внутри пористой вставки Z2 - Z1)
        double porousLength = mp.Z2() - mp.Z1();
        this.N_porous = Math.max(3, (int) Math.round(porousLength / mp.h()) + 1);
        this.zGridPorous = new double[N_porous];
        for (int i = 0; i < N_porous; i++) {
            zGridPorous[i] = mp.Z1() + i * mp.h();
        }

        this.cOld = new double[N_porous];
        this.cNew = new double[N_porous];
        this.sOld = new double[N_porous];
        this.sNew = new double[N_porous];
    }

    /**
     * Сброс концентраций частиц к начальному чистому состоянию (t = 0)
     */
    public void resetTransport() {
        for (int i = 0; i < N_porous; i++) {
            cOld[i] = 0;
            cNew[i] = 0;
            sOld[i] = 0;
            sNew[i] = 0;
        }
        currentTime = 0.0;
    }

    /**
     * Расчет поля давления p(z) вдоль всей трубки (интегрирование от выхода ко входу)
     * @param Q передается в м^3/с (если в мл/с, нужно умножить на 1e-6)
     */
    public void calculatePressure(double Q) {
        double K_val = (mp.K() > 0) ? mp.K() : 1.0e-9;

        // На выходе задаем граничное давление
        pressure[N_total - 1] = mp.P_out();

        for (int i = N_total - 2; i >= 0; i--) {
            double zMid = (zGridTotal[i] + zGridTotal[i + 1]) / 2.0;
            double dp_dz;

            if (zMid > mp.Z1() && zMid < mp.Z2()) {
                // Закон Дарси внутри пористой среды
                dp_dz = (mp.Mu() * Q) / (K_val * A);
            } else {
                // Закон Пуазёйля на свободных участках
                dp_dz = (8 * mp.Mu() * Q) / (Math.PI * mp.R() * mp.R() * mp.R() * mp.R());
            }

            pressure[i] = pressure[i + 1] + dp_dz * mp.h();
        }
    }

    /**
     * Расчет числа Рейнольдса в свободной цилиндрической трубке: Re = (rho * U * 2R) / mu
     */
    public double calculateReynolds(double Q_m3s, double rho) {
        if (Q_m3s <= 0 || mp.Mu() <= 0) return 0.0;
        double meanVelocity = Q_m3s / A;
        return (rho * meanVelocity * (2.0 * mp.R())) / mp.Mu();
    }

    /**
     * Один временной шаг явной схемы конвекции-диффузии-удержания (Upwind)
     * @param Q объемный расход, м^3/с
     * @param injectActive флаг: идет ли впрыск частиц на входе в пористую среду
     */
    /*
    public void stepTransport(double Q, boolean injectActive) {
        if (Q <= 0) return;
        // Скорость фильтрации u = Q / (epsilon * A)
        double u = Q / (mp.Epsilon() * A);
        double h = mp.h();
        double tau = mp.tau();

        // Граничное условие на входе в пористую среду (z = z1)
        cOld[0] = injectActive ? mp.C0() : 0.0;
        cNew[0] = cOld[0];

        for (int i = 1; i < N_porous - 1; i++) {
            // Конвекция: левая противопоточная разность (Upwind) для устойчивости
            double convection = u * (cOld[i] - cOld[i - 1]) / h;

            // Диффузия-дисперсия: центральная разность
            double diffusion = (cOld[i + 1] - 2.0 * cOld[i] + cOld[i - 1]) * mp.Deff() / (h * h);

            // Удержание средой (убыль в жидкости)
            double retention = mp.ka() * cOld[i];

            sNew[i] = sOld[i] + tau * mp.Epsilon() * mp.ka() * cOld[i];
            cNew[i] = cOld[i] + mp.tau() * (-convection + diffusion - retention);

            if (cNew[i] < 0) cNew[i] = 0; // физическое ограничение
        }

        // Граничное условие на выходе: свободный вынос (dC/dz = 0)
        cNew[N_porous - 1] = cNew[N_porous - 2];
        sNew[N_porous - 1] = sOld[N_porous - 1] + tau * (mp.Epsilon() * mp.ka() * cOld[N_porous - 1]);

        // Обновляем слои
        System.arraycopy(cNew, 0, cOld, 0, N_porous);
        System.arraycopy(sNew, 0, sOld, 0, N_porous);

        currentTime += mp.tau();
    }
    */

    /**
     * РЕЖИМ 1: Один шаг по времени (на величину mp.tau()).
     * Реализован по НЕЯВНОЙ безусловно устойчивой схеме (метод прогонки Томаса):
     * работает без переполнения и взрывов при ЛЮБЫХ значениях h и tau!
     */
    public void stepTransport(double Q_m3s, boolean injectActive) {
        if (Q_m3s <= 0) return;

        double u = Q_m3s / (mp.Epsilon() * A);
        double h = (mp.Z2() - mp.Z1()) / (N_porous - 1);
        double tau = mp.tau();

        // Безразмерные сеточные числа конвекции, диффузии и удержания
        double alpha = (u * tau) / h;
        double beta = (mp.Deff() * tau) / (h * h);
        double gamma = mp.ka() * tau;

        // Коэффициенты трехдиагональной матрицы: -A_i * C_{i-1} + B_i * C_i - C_i * C_{i+1} = D_i
        double aCoeff = alpha + beta;
        double bCoeff = 1.0 + alpha + 2.0 * beta + gamma;
        double cCoeff = beta;

        // Прямой ход метода прогонки
        double[] cStar = new double[N_porous];
        double[] dStar = new double[N_porous];

        // Граничное условие на входе (i = 0)
        double cInlet = injectActive ? mp.C0() : 0.0;
        cStar[0] = 0.0;
        dStar[0] = cInlet;

        for (int i = 1; i < N_porous - 1; i++) {
            double denom = bCoeff - aCoeff * cStar[i - 1];
            cStar[i] = cCoeff / denom;
            dStar[i] = (cOld[i] + aCoeff * dStar[i - 1]) / denom;
        }

        // Правая граница (i = N_porous - 1): условие свободного выноса dC/dz = 0
        double bLast = 1.0 + alpha + beta + gamma;
        double denomLast = bLast - aCoeff * cStar[N_porous - 2];
        cNew[N_porous - 1] = (cOld[N_porous - 1] + aCoeff * dStar[N_porous - 2]) / denomLast;

        // Обратный ход метода прогонки
        for (int i = N_porous - 2; i >= 0; i--) {
            cNew[i] = dStar[i] + cStar[i] * cNew[i + 1];
            if (cNew[i] < 0.0) cNew[i] = 0.0;
        }

        // Обновляем накопленную концентрацию удержанных частиц S(z, t)
        for (int i = 0; i < N_porous; i++) {
            sNew[i] = sOld[i] + tau * (mp.Epsilon() * mp.ka() * cNew[i]);
        }

        System.arraycopy(cNew, 0, cOld, 0, N_porous);
        System.arraycopy(sNew, 0, sOld, 0, N_porous);
        currentTime += tau;
    }

    /**
     * РЕЖИМ 2: Сразу всё решение целиком от t = 0 до totalTime
     * @param Q             объемный расход, м^3/с
     * @param totalTime         общее время моделирования, с
     * @param injectionDuration длительность впрыска частиц на входе, с
     */
    public void solveFullTransport(double Q, double totalTime, double injectionDuration) {
        resetTransport();
        if (totalTime <= 0 || mp.tau() <= 0) return;

        int totalSteps = (int) Math.round(totalTime / mp.tau());
        for (int step = 0; step < totalSteps; step++) {
            boolean inject = currentTime <= injectionDuration;
            stepTransport(Q, inject);
        }
    }

    /**
     * Определение проницаемости K по показаниям стенда: K = (mu * Q * Lp) / (A * deltaP)
     */
    public static double calculateKFromExperiment(double Q_m3s, double deltaP_Pa, double Lp_m, double R_m, double mu) {
        if (deltaP_Pa <= 0 || Q_m3s <= 0) return 1.0e-9;
        double A = Math.PI * R_m * R_m;
        return (mu * Q_m3s * Lp_m) / (A * deltaP_Pa);
    }

    // Геттеры
    public double[] getZGridTotal() { return zGridTotal; }
    public double[] getPressure() { return pressure; }
    public double[] getZGridPorous() { return zGridPorous; }
    public double[] getC() { return cOld; }
    public double[] getS() { return sOld; }
    public int getN_total() { return N_total; }
    public int getN_porous() { return N_porous; }
    public double getCurrentTime() { return currentTime; }
}
