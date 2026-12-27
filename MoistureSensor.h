#pragma once

#include <Arduino.h>

#include "Config.h"
#include "Hardware.h"

enum class SensorStatus {
  OK,
  NOT_CALIBRATED,
  OUT_OF_RANGE,
  SIMULATED_FAULT
};

class MoistureSensor {

private:
  int rawValue = 0;
  int humidity = -1;
  int displayHumidity = -1;

  unsigned long startedAt = 0;

  SensorStatus status =
    SensorStatus::NOT_CALIBRATED;

  // Segnala una misurazione non utilizzabile
  void invalidate(SensorStatus newStatus) {

    status = newStatus;

    humidity = -1;
    displayHumidity = -1;
  }

public:

  // Inizializzazione sensore
  void begin() {

    Hardware::beginSensor();

    startedAt = millis();
  }

  // Aggiornamento misurazione
  void update() {

    long sum = 0;

    // Media delle letture consecutive
    for (int i = 0; i < SENSOR_SAMPLES; i++) {
      sum += Hardware::readMoisture();
    }

    rawValue = sum / SENSOR_SAMPLES;

    // Guasto artificiale per il collaudo
    if (
      SIMULATION_MODE &&
      TEST_SENSOR_FAULT &&
      millis() - startedAt >=
        TEST_SENSOR_FAULT_AFTER_MS
    ) {
      invalidate(SensorStatus::SIMULATED_FAULT);
      return;
    }

    // Calibrazione assente
    if (!ADC_CALIBRATION_CONFIRMED) {

      invalidate(SensorStatus::NOT_CALIBRATED);
      return;
    }

    // Controllo plausibilita della lettura
    if (
      rawValue < ACTIVE_CALIBRATION.minValidAdc ||
      rawValue > ACTIVE_CALIBRATION.maxValidAdc
    ) {
      invalidate(SensorStatus::OUT_OF_RANGE);
      return;
    }

    status = SensorStatus::OK;

    // Direzione della calibrazione
    int direction =
      ACTIVE_CALIBRATION.wetAdc >
      ACTIVE_CALIBRATION.dryAdc
        ? 1
        : -1;

    // Margine di stabilizzazione agli estremi
    int dryLimit =
      ACTIVE_CALIBRATION.dryAdc +
      direction * ADC_EDGE_MARGIN;

    int wetLimit =
      ACTIVE_CALIBRATION.wetAdc -
      direction * ADC_EDGE_MARGIN;

    // Conversione in umidita relativa
    humidity = constrain(
      map(rawValue, dryLimit, wetLimit, 0, 100),
      0,
      100
    );

    // Stabilizzazione OLED
    if (
      displayHumidity == -1 ||
      abs(humidity - displayHumidity)
        >= HUMIDITY_DEADBAND ||
      humidity == 0 ||
      humidity == 100
    ) {
      displayHumidity = humidity;
    }
  }

  // Verifica validita misurazione
  bool isValid() const {
    return status == SensorStatus::OK;
  }

  // Diagnostica sensore
  const char* getDiagnostic() const {

    switch (status) {

      case SensorStatus::OK:
        return "OK";

      case SensorStatus::NOT_CALIBRATED:
        return "ADC non calibrato";

      case SensorStatus::OUT_OF_RANGE:
        return "ADC fuori range";

      case SensorStatus::SIMULATED_FAULT:
        return "Guasto simulato";
    }

    return "Errore sensore";
  }

  int getRawValue() const {
    return rawValue;
  }

  int getHumidity() const {
    return humidity;
  }

  int getDisplayHumidity() const {
    return displayHumidity;
  }
};