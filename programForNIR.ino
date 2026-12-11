// ========== ОПРЕДЕЛЕНИЕ ПИНОВ (ВЫВОДОВ) ARDUINO ==========
#define POMP_PIN 9         // Перенесено на D9 для поддержки аппаратного ШИМ (PWM)!
#define FIRST_SPEED 2      // Первый датчик расхода (прерывание INT0)
#define SECOND_SPEED 3     // Второй датчик расхода (прерывание INT1)
#define BUTTON_PIN 7       // Кнопка включения/выключения помпы
#define FIRST_PRESSURE A0  // Первый датчик давления
#define SECOND_PRESSURE A3 // Второй датчик давления

// ========== НАСТРОЙКИ ДАТЧИКОВ ДАВЛЕНИЯ ==========
const bool INVERT_PRESSURE = true;             // true, если 4.5V в покое (падающая шкала)
const float MAX_PRESSURE_PA = 15.0f * 6894.757f; // 15 PSI ≈ 103421.3 Па

// ========== ГЛОБАЛЬНЫЕ ПЕРЕМЕННЫЕ ==========
bool flag = 0;                     // Состояние помпы: 0 - выкл, 1 - вкл
byte pumpPower = 255;              // Мощность ШИМ от 0 до 255 (по умолчанию 100%)
uint32_t varTime = 0;              // Таймер периодической отправки данных
unsigned long sendInterval = 1000; // Интервал отправки данных в мс

volatile uint16_t varF1 = 0;       // Счетчики импульсов от расходомеров
volatile uint16_t varF2 = 0; 

// ========== ОБРАБОТЧИКИ ПРЕРЫВАНИЙ РАСХОДОМЕРОВ ==========
void funCountInt1() { varF1++; }
void funCountInt2() { varF2++; }

// ========== РАСЧЁТ СКОРОСТИ ПОТОКА (YF-S401) ==========
float getSpeed(float f) {
  if (f <= 0.0f) return 0.0f;
  return f / (f * 5.9f + 4570.0f); // Расход в л/с
}

// ========== ЧТЕНИЕ ДАТЧИКОВ ДАВЛЕНИЯ ==========
void getPressure(float* pressure) {
  analogRead(FIRST_PRESSURE);
  delayMicroseconds(50);
  int raw1 = analogRead(FIRST_PRESSURE);

  analogRead(SECOND_PRESSURE);
  delayMicroseconds(50);
  int raw2 = analogRead(SECOND_PRESSURE);

  float voltage1 = (float)raw1 * (5.0f / 1023.0f);
  float voltage2 = (float)raw2 * (5.0f / 1023.0f);

  float pressure_Pa1, pressure_Pa2;

  if (INVERT_PRESSURE) {
    pressure_Pa1 = (4.5f - voltage1) / 4.0f * MAX_PRESSURE_PA;
    pressure_Pa2 = (4.5f - voltage2) / 4.0f * MAX_PRESSURE_PA;
  } else {
    pressure_Pa1 = (voltage1 - 0.5f) / 4.0f * MAX_PRESSURE_PA;
    pressure_Pa2 = (voltage2 - 0.5f) / 4.0f * MAX_PRESSURE_PA;
  }

  if (pressure_Pa1 < 0.0f) pressure_Pa1 = 0.0f;
  if (pressure_Pa2 < 0.0f) pressure_Pa2 = 0.0f;

  pressure[0] = pressure_Pa1 / 1000.0f; // Перевод в кПа
  pressure[1] = pressure_Pa2 / 1000.0f;
}

// ========== ПРИМЕНЕНИЕ СОСТОЯНИЯ ПОМПЫ ==========
void applyPumpState() {
  if (flag) {
    analogWrite(POMP_PIN, pumpPower);
  } else {
    analogWrite(POMP_PIN, 0);
  }
}

// ========== ОБРАБОТКА ВХОДЯЩИХ КОМАНД С ПК ==========
void checkSerialCommands() {
  while (Serial.available() > 0) {
    char cmd = Serial.read();

    // Переключение ВКЛ/ВЫКЛ
    if (cmd == 'P' || cmd == 'p') {
      flag = !flag;
      applyPumpState();
      Serial.print("Помпа: ");
      Serial.println(flag ? "ВКЛ" : "ВЫКЛ");
    }
    // Принудительное включение
    else if (cmd == '1') {
      flag = 1;
      applyPumpState();
      Serial.println("Помпа: ВКЛ");
    }
    // Принудительное выключение
    else if (cmd == '0') {
      flag = 0;
      applyPumpState();
      Serial.println("Помпа: ВЫКЛ");
    }
    // Установка мощности: команда S (Speed) или W (Watt/Power), например S180
    else if (cmd == 'S' || cmd == 's' || cmd == 'W' || cmd == 'w') {
      int val = Serial.parseInt();
      val = constrain(val, 0, 255);
      pumpPower = (byte)val;

      // Если мощность задана больше 0, автоматически активируем помпу
      if (pumpPower > 0) {
        flag = 1;
      } else {
        flag = 0;
      }
      applyPumpState();

      Serial.print("Установлена мощность ШИМ: ");
      Serial.print(pumpPower);
      Serial.print(" / 255 (");
      Serial.print((int)((pumpPower / 255.0f) * 100.0f));
      Serial.println("%)");
    }
    // Настройка интервала отправки данных: T500
    else if (cmd == 'T' || cmd == 't') {
      long newInterval = Serial.parseInt();
      if (newInterval >= 100 && newInterval <= 10000) {
        sendInterval = newInterval;
      }
    }
  }
}

// ========== ВЫВОД ДАННЫХ ПО ТАЙМЕРУ ==========
void printAll() {
  unsigned long currentMillis = millis();

  if (currentMillis - varTime >= sendInterval) {
    float actualDeltaSec = (float)(currentMillis - varTime) / 1000.0f;
    varTime = currentMillis;

    noInterrupts();
    uint16_t f1_counts = varF1;
    uint16_t f2_counts = varF2;
    varF1 = 0;
    varF2 = 0;
    interrupts();

    float freq1 = (float)f1_counts / actualDeltaSec;
    float freq2 = (float)f2_counts / actualDeltaSec;

    float speed1_mls = getSpeed(freq1) * 1000.0f;
    float speed2_mls = getSpeed(freq2) * 1000.0f;

    float pressure[2];
    getPressure(pressure);

    Serial.print(speed1_mls, 2); Serial.print(",");
    Serial.print(speed2_mls, 2); Serial.print(",");
    Serial.print(pressure[0], 2); Serial.print(",");
    Serial.println(pressure[1], 2);
  }
}

// ========== ОБРАБОТКА АППАРАТНОЙ КНОПКИ ==========
void pompButton() {
  static bool lastButtonState = HIGH;
  static unsigned long debounceStartTime = 0;
  static bool waitingForDebounce = false;

  bool currentButtonState = digitalRead(BUTTON_PIN);

  if (lastButtonState == HIGH && currentButtonState == LOW && !waitingForDebounce) {
    debounceStartTime = millis();
    waitingForDebounce = true;
  }

  if (waitingForDebounce && (millis() - debounceStartTime >= 50)) {
    if (digitalRead(BUTTON_PIN) == LOW) {
      flag = !flag;
      applyPumpState();
      Serial.print("Помпа (кнопка): ");
      Serial.println(flag ? "ВКЛ" : "ВЫКЛ");
    }
    waitingForDebounce = false;
  }

  if (currentButtonState == HIGH) {
    waitingForDebounce = false;
  }

  lastButtonState = currentButtonState;
}

// ========== НАСТРОЙКА ==========
void setup() {
  Serial.begin(9600);

  pinMode(POMP_PIN, OUTPUT);
  applyPumpState();

  pinMode(FIRST_SPEED, INPUT);
  attachInterrupt(digitalPinToInterrupt(FIRST_SPEED), funCountInt1, RISING);

  pinMode(SECOND_SPEED, INPUT);
  attachInterrupt(digitalPinToInterrupt(SECOND_SPEED), funCountInt2, RISING);

  pinMode(BUTTON_PIN, INPUT_PULLUP);

  Serial.println("Система запущена. Управление помпой: 1-вкл, 0-выкл, P-переключить, S(0-255)-мощность");
}

// ========== ГЛАВНЫЙ ЦИКЛ ==========
void loop() {
  checkSerialCommands();
  pompButton();
  printAll();
}