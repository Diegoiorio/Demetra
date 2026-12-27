#pragma once

#include <Arduino.h>
#include "Config.h"

// true = avvio automatico della simulazione
// false = richiede il comando seriale A
constexpr bool SIMULATION_AUTO_ARM = true;

// Letture valide necessarie prima dell'abilitazione
constexpr int STARTUP_VALID_SAMPLES = 3;

class StartupSafety {

private:
  bool armed = false;
  bool stopped = false;

  int validSamples = 0;

  bool canArm() const {

    return SIMULATION_MODE &&
      ADC_CALIBRATION_CONFIRMED &&
      ACTIVE_PUMP_CALIBRATION.confirmed &&
      validSamples >= STARTUP_VALID_SAMPLES &&
      !stopped;
  }

public:

  // Aggiornamento controlli iniziali
  void update(
    bool sensorValid,
    bool irrigationError
  ) {

    if (!sensorValid || irrigationError) {

      validSamples = 0;
      armed = false;

      return;
    }

    if (validSamples < STARTUP_VALID_SAMPLES) {
      validSamples++;
    }

    if (SIMULATION_AUTO_ARM && canArm()) {
      armed = true;
    }
  }

  // Abilitazione manuale
  bool arm() {

    if (!canArm()) {
      return false;
    }

    armed = true;

    return true;
  }

  // Arresto manuale bloccante
  void emergencyStop() {

    armed = false;
    stopped = true;
  }

  // Verifica autorizzazione operativa
  bool isArmed() const {

    return armed &&
      !stopped &&
      SIMULATION_MODE &&
      ADC_CALIBRATION_CONFIRMED &&
      ACTIVE_PUMP_CALIBRATION.confirmed;
  }

  // Stato da mostrare quando non abilitato
  const char* getStatus() const {

    if (stopped) {
      return "Stop manuale";
    }

    if (!SIMULATION_MODE) {
      return "Diagnostica";
    }

    if (!ADC_CALIBRATION_CONFIRMED) {
      return "Calibrazione ADC";
    }

    if (!ACTIVE_PUMP_CALIBRATION.confirmed) {
      return "Calibrazione pompa";
    }

    if (isArmed()) {
      return nullptr;
    }

    if (validSamples < STARTUP_VALID_SAMPLES) {
      return "Avvio sicuro";
    }

    return "Attesa ARM";
  }

  // Informazioni contestuali
  const char* getMessage() const {

    if (stopped) {
      return "Riavvio richiesto";
    }

    if (!SIMULATION_MODE) {
      return "Pompa disabilitata";
    }

    if (!ADC_CALIBRATION_CONFIRMED) {
      return "ADC non calibrato";
    }

    if (!ACTIVE_PUMP_CALIBRATION.confirmed) {
      return "Pompa non calibrata";
    }

    if (isArmed()) {
      return nullptr;
    }

    if (validSamples < STARTUP_VALID_SAMPLES) {
      return "Attesa letture";
    }

    return "Seriale: A";
  }
};