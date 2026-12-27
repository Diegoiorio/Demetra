#pragma once

#include <Arduino.h>
#include "Config.h"
#include "Pump.h"
#include "WaterBudget.h"
#include "ProfileStore.h"

enum class IrrigationState {
  MONITORING,
  WATERING,
  ABSORBING,
  WAITING_LIMIT,
  ERROR
};

class Irrigation {

private:
  Pump& pump;
  WaterBudget budget;

  IrrigationState state =
    IrrigationState::MONITORING;

  // Temporizzazioni
  unsigned long absorptionStartedAt = 0;
  unsigned long lastDoseAt = 0;
  unsigned long lastDoseCompletedAt = 0;

  // Stato operativo
  bool hasWatered = false;
  bool hasCompletedDose = false;
  bool armed = SIMULATION_MODE;

  // Contatori
  int drySamples = 0;
  int doseCount = 0;
  int ineffectiveDoses = 0;

  int humidityBeforeDose = 0;

  const char* errorMessage = "";

  bool intervalElapsed() const {

    return !hasWatered ||
      millis() - lastDoseAt >=
        MIN_PUMP_INTERVAL_MS;
  }

  // Arresto di sicurezza
  void fail(const char* message) {

    pump.stop();

    errorMessage = message;
    state = IrrigationState::ERROR;
  }

  // Avvio nuova dose
  void startDose(int humidity) {

    if (doseCount >= MAX_DOSES_PER_CYCLE) {

      fail("Limite dosi raggiunto");
      return;
    }

    if (!budget.canWater()) {

      state = IrrigationState::WAITING_LIMIT;
      return;
    }

    // Controllo calibrazione pompa
    if (!ACTIVE_PUMP_CALIBRATION.confirmed) {

      fail("Pompa non calibrata");
      return;
    }

    // Controllo durata calcolata
    if (pump.calculateDurationMs(doseMl()) == 0) {

      fail("Durata dose non valida");
      return;
    }

    // Richiesta dose in millilitri
    if (!pump.startDose(doseMl())) {

      fail("Avvio pompa rifiutato");
      return;
    }

    // Aggiornamento budget idrico
    if (!budget.recordDose()) {

      fail("Errore registrazione dose");
      return;
    }

    humidityBeforeDose = humidity;

    doseCount++;

    lastDoseAt = millis();
    hasWatered = true;

    state = IrrigationState::WATERING;
  }

public:

  Irrigation(Pump& pumpInstance)
    : pump(pumpInstance) {
  }

  // Segnalazione guasti esterni
  void reportSensorFault(const char* message) {

    if (state != IrrigationState::ERROR) {
      fail(message);
    } else {
      pump.stop();
    }
  }

  // Aggiornamento macchina a stati
  void update(int humidity) {

    budget.update();
    if(ProfileStore::needsImport()){ pump.stop(); return; }

    if (!SIMULATION_MODE) {

      pump.stop();
      return;
    }

    if (humidity < 0 || humidity > 100) {

      reportSensorFault("Umidita non valida");
      return;
    }

    switch (state) {

      // MONITORAGGIO
      case IrrigationState::MONITORING:

        if (humidity >= ACTIVE_PROFILE.minHumidity) {

          armed = true;
          drySamples = 0;

        }
        else if (armed) {

          if (drySamples < REQUIRED_DRY_SAMPLES) {
            drySamples++;
          }

          if (
            drySamples >= REQUIRED_DRY_SAMPLES &&
            intervalElapsed()
          ) {
            doseCount = 0;
            ineffectiveDoses = 0;

            startDose(humidity);
          }
        }

        break;

      // IRRIGAZIONE
      case IrrigationState::WATERING:

        if (!pump.isActive()) {

          hasCompletedDose = true;
          lastDoseCompletedAt = millis();

          absorptionStartedAt = millis();

          state = IrrigationState::ABSORBING;
        }

        break;

      // ASSORBIMENTO
      case IrrigationState::ABSORBING:

        if (
          millis() - absorptionStartedAt
            < ABSORPTION_TIME_MS
        ) {
          break;
        }

        if (humidity >= ACTIVE_PROFILE.targetHumidity) {

          drySamples = 0;
          state = IrrigationState::MONITORING;

          break;
        }

        if (!intervalElapsed()) {
          break;
        }

        if (
          humidity - humidityBeforeDose
            < MIN_HUMIDITY_INCREASE
        ) {
          ineffectiveDoses++;
        } else {
          ineffectiveDoses = 0;
        }

        if (
          ineffectiveDoses >= MAX_INEFFECTIVE_DOSES
        ) {
          fail("Umidita non aumenta");
          break;
        }

        startDose(humidity);

        break;

      // ATTESA LIMITE
      case IrrigationState::WAITING_LIMIT:

        pump.stop();

        if (budget.canWater()) {

          drySamples = 0;
          doseCount = 0;
          ineffectiveDoses = 0;

          state = IrrigationState::MONITORING;
        }

        break;

      // ERRORE
      case IrrigationState::ERROR:

        pump.stop();

        break;
    }
  }

  // Stato corrente
  const char* getStatus() const {

    switch (state) {

      case IrrigationState::MONITORING:
        return ProfileStore::needsImport() ? "Importa da app" : "Monitoraggio";

      case IrrigationState::WATERING:
        return "Irrigazione";

      case IrrigationState::ABSORBING:
        return "Assorbimento";

      case IrrigationState::WAITING_LIMIT:
        return "Attesa limite";

      case IrrigationState::ERROR:
        return "Errore";
    }

    return "Sconosciuto";
  }

  IrrigationState getState() const { return state; }
  bool selectProfile(ProfileStore::Command cmd) {
    if (!SIMULATION_MODE || state != IrrigationState::MONITORING || pump.isActive()) return false;
    if (!ProfileStore::valid(cmd)) return false;
    if (ProfileStore::legacy<0 && !memcmp(&cmd,&ProfileStore::current,sizeof cmd)) return true;
    PlantProfile next = ProfileStore::profile(cmd);
    int dose = ACTIVE_POT.doseOverrideMl > 0 ? ACTIVE_POT.doseOverrideMl : next.doseMl;
    int limit = ACTIVE_POT.maxWaterOverrideMl > 0 ? ACTIVE_POT.maxWaterOverrideMl : next.maxDailyWaterMl;
    if (next.minHumidity < 0 || next.targetHumidity > 100 ||
        next.minHumidity >= next.targetHumidity || limit < dose ||
        !pump.calculateDurationMs(dose)) return false;
    if (!ProfileStore::save(cmd)) return false;
    ACTIVE_PROFILE = ProfileStore::profile(ProfileStore::current);
    drySamples = doseCount = ineffectiveDoses = 0;
    return true;
  }
  unsigned long getDoseDurationMs() const { return pump.getDurationMs(); }
  bool isDelivering() const { return pump.isActive(); }
  unsigned long getIntervalLeft() const {
    unsigned long elapsed = millis() - lastDoseAt;
    return !hasWatered || elapsed >= MIN_PUMP_INTERVAL_MS
      ? 0 : MIN_PUMP_INTERVAL_MS - elapsed;
  }

  const char* getError() const {
    return errorMessage;
  }

  int getDoseCount() const {
    return doseCount;
  }

  int getWaterUsedMl() const {
    return budget.getUsedMl();
  }

  int getRemainingWaterMl() const {
    return budget.getRemainingMl();
  }

  bool hasLastWatering() const {
    return hasCompletedDose;
  }

  unsigned long getLastWateringAgeMs() const {

    return hasCompletedDose
      ? millis() - lastDoseCompletedAt
      : 0;
  }

  // Etichetta timer
  const char* getTimerLabel() const {

    switch (state) {

      case IrrigationState::WATERING:
        return "Fine dose";

      case IrrigationState::ABSORBING:

        if (
          millis() - absorptionStartedAt
            < ABSORPTION_TIME_MS
        ) {
          return "Assorbimento";
        }

        return "Intervallo";

      case IrrigationState::WAITING_LIMIT:
        return "Sblocco";

      default:
        return nullptr;
    }
  }

  // Tempo residuo
  unsigned long getTimerRemainingMs() const {

    unsigned long elapsed;

    switch (state) {

      case IrrigationState::WATERING:

        return pump.getRemainingMs();

      case IrrigationState::ABSORBING:

        elapsed = millis() - absorptionStartedAt;

        if (elapsed < ABSORPTION_TIME_MS) {

          return ABSORPTION_TIME_MS - elapsed;
        }

        elapsed = millis() - lastDoseAt;

        return elapsed >= MIN_PUMP_INTERVAL_MS
          ? 0
          : MIN_PUMP_INTERVAL_MS - elapsed;

      case IrrigationState::WAITING_LIMIT:

        return budget.getWaitMs();

      default:
        return 0;
    }
  }
};
