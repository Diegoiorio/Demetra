#pragma once

#include <Arduino.h>
#include <Wire.h>

namespace Hardware {

  // ==========================================
  // ARDUINO UNO R4 WIFI
  // ==========================================

  #if defined(ARDUINO_UNOR4_WIFI) || \
      defined(ARDUINO_UNOWIFIR4)

    constexpr const char* BOARD_NAME =
      "Arduino UNO R4 WiFi";

    constexpr bool IS_UNO_R4 = true;

    constexpr int SENSOR_PIN = A0;
    constexpr int PUMP_PIN = 8;

    constexpr int SDA_PIN = A4;
    constexpr int SCL_PIN = A5;

    constexpr int ADC_RESOLUTION = 10;

    inline bool beginI2C() {
      Wire.begin();
      return true;
    }

    inline void beginSensor() {
      analogReadResolution(ADC_RESOLUTION);
    }

  // ==========================================
  // ESP32 CLASSICO (WROOM)
  // ==========================================

  #elif defined(ARDUINO_ARCH_ESP32) && \
        defined(CONFIG_IDF_TARGET_ESP32)

    constexpr const char* BOARD_NAME =
      "ESP32";

    constexpr bool IS_UNO_R4 = false;

    constexpr int SENSOR_PIN = 34;
    constexpr int PUMP_PIN = 25;

    constexpr int SDA_PIN = 21;
    constexpr int SCL_PIN = 22;

    constexpr int ADC_RESOLUTION = 12;

    inline bool beginI2C() {

      if (!Wire.setPins(SDA_PIN, SCL_PIN)) {
        return false;
      }

      return Wire.begin();
    }

    inline void beginSensor() {

      analogReadResolution(ADC_RESOLUTION);

      analogSetPinAttenuation(
        SENSOR_PIN,
        ADC_11db
      );
    }

  #else

    #error "Scheda non supportata da Demetra"

  #endif

  // ==========================================
  // FUNZIONI HARDWARE COMUNI
  // ==========================================

  inline int readMoisture() {
    return analogRead(SENSOR_PIN);
  }

  inline void beginPump() {

    #if defined(ARDUINO_ARCH_ESP32)

      pinMode(PUMP_PIN, OUTPUT);
      digitalWrite(PUMP_PIN, LOW);

    #else

      digitalWrite(PUMP_PIN, LOW);
      pinMode(PUMP_PIN, OUTPUT);

    #endif
  }

  inline void setPumpOutput(bool active) {

    digitalWrite(
      PUMP_PIN,
      active ? HIGH : LOW
    );
  }
}