#pragma once

#include <Arduino.h>

#include "Config.h"
#include "Hardware.h"

class Pump {

private:
  bool active = false;

  unsigned long startedAt = 0;
  unsigned long duration = 0;

public:

  // Inizializzazione sicura
  void begin() {

    Hardware::beginPump();

    active = false;
  }

  // Calcolo della portata in ml/s
  float getFlowRateMlPerSecond() const {

    if (
      !ACTIVE_PUMP_CALIBRATION.confirmed ||
      ACTIVE_PUMP_CALIBRATION.measuredVolumeMl <= 0 ||
      ACTIVE_PUMP_CALIBRATION.measurementDurationMs == 0
    ) {
      return 0.0f;
    }

    return
      ACTIVE_PUMP_CALIBRATION.measuredVolumeMl *
      1000.0f /
      ACTIVE_PUMP_CALIBRATION.measurementDurationMs;
  }

  // Calcolo durata da una dose in millilitri
  unsigned long calculateDurationMs(int volumeMl) const {

    if (
      volumeMl <= 0 ||
      !ACTIVE_PUMP_CALIBRATION.confirmed
    ) {
      return 0;
    }

    int calibratedVolume =
      ACTIVE_PUMP_CALIBRATION.measuredVolumeMl;

    unsigned long calibratedDuration =
      ACTIVE_PUMP_CALIBRATION.measurementDurationMs;

    if (
      calibratedVolume <= 0 ||
      calibratedDuration == 0
    ) {
      return 0;
    }

    // Calcolo a 64 bit per evitare overflow
    uint64_t calculatedDuration =
      static_cast<uint64_t>(volumeMl) *
      calibratedDuration /
      calibratedVolume;

    // Rifiuta durate non valide o eccessive
    if (
      calculatedDuration == 0 ||
      calculatedDuration > PUMP_MAX_RUN_MS
    ) {
      return 0;
    }

    return static_cast<unsigned long>(
      calculatedDuration
    );
  }

  // Avvio irrigazione in millilitri
  bool startDose(int volumeMl) {

    // La pompa reale resta disabilitata
    if (!SIMULATION_MODE || active) {
      return false;
    }

    // Controllo calibrazioni
    if (
      !ADC_CALIBRATION_CONFIRMED ||
      !ACTIVE_PUMP_CALIBRATION.confirmed
    ) {
      return false;
    }

    unsigned long calculatedDuration =
      calculateDurationMs(volumeMl);

    if (calculatedDuration == 0) {
      return false;
    }

    duration = calculatedDuration;
    startedAt = millis();

    active = true;

    Hardware::setPumpOutput(true);

    return true;
  }

  // Spegnimento pompa
  void stop() {

    Hardware::setPumpOutput(false);

    active = false;
  }

  // Controllo continuo temporizzazione
  void update() {

    if (!active) {
      return;
    }

    unsigned long elapsed =
      millis() - startedAt;

    if (
      elapsed >= duration ||
      elapsed >= PUMP_MAX_RUN_MS
    ) {
      stop();
    }
  }

  // Tempo residuo della dose
  unsigned long getRemainingMs() const {

    if (!active) {
      return 0;
    }

    unsigned long elapsed =
      millis() - startedAt;

    return elapsed >= duration
      ? 0
      : duration - elapsed;
  }

  // Durata della dose programmata
  unsigned long getDurationMs() const {
    return duration;
  }

  // Stato corrente
  bool isActive() const {
    return active;
  }
};