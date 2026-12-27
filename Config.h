#pragma once

#include <Arduino.h>

#include "Hardware.h"
#include "PlantProfiles.h"

// ==========================================
// MODALITA OPERATIVA
// ==========================================

constexpr bool SIMULATION_MODE = true;

// Seleziona un solo collegamento. In diagnostica le radio restano spente.
#define DEMETRA_NONE 0
#define DEMETRA_WIFI 1
#define DEMETRA_BLUETOOTH 2
#ifndef CONNECTION_MODE
#define CONNECTION_MODE DEMETRA_BLUETOOTH
#endif

// ==========================================
// SELEZIONE PIANTA
// ==========================================

// ==========================================
// CONFIGURAZIONE VASO
// ==========================================

struct PotProfile {
  int diameterCm;
  int depthCm;

  const char* substrate;

  int doseOverrideMl;
  int maxWaterOverrideMl;
};

constexpr PotProfile ACTIVE_POT = {
  15,                 // Diametro vaso (cm)
  10,                 // Profondita vaso (cm)
  "Non identificato",  // Tipo substrato
  0,                  // Dose personalizzata (ml)
  0                   // Budget personalizzato (ml)
};

// Override:
// 0 = usa il profilo della pianta
// > 0 = usa il valore personalizzato del vaso

// ==========================================
// DISPLAY
// ==========================================

constexpr int SCREEN_WIDTH = 128;
constexpr int SCREEN_HEIGHT = 64;
constexpr int OLED_ADDRESS = 0x3C;
constexpr bool ANIMATED_DISPLAY = true;
constexpr bool SHOW_STARTUP_ANIMATION = true;
constexpr unsigned long STARTUP_ANIMATION_MS = 5500;
constexpr unsigned long ANIMATION_FRAME_MS = 80;

// ==========================================
// CALIBRAZIONE SENSORE
// ==========================================

struct SensorCalibration {

  int dryAdc;
  int wetAdc;

  int minValidAdc;
  int maxValidAdc;

  bool confirmed;
};

constexpr int ADC_FULL_SCALE =
  (1UL << Hardware::ADC_RESOLUTION) - 1;

// Calibrazione potenziometro
constexpr SensorCalibration SIMULATION_CALIBRATION =
  Hardware::IS_UNO_R4
    ? SensorCalibration{0, 722, 0, 760, true}
    : SensorCalibration{0, 4095, 0, 4095, false};

// Sensore reale non ancora calibrato
constexpr SensorCalibration REAL_CALIBRATION = {
  0,
  ADC_FULL_SCALE,
  0,
  ADC_FULL_SCALE,
  false
};

constexpr SensorCalibration ACTIVE_CALIBRATION =
  SIMULATION_MODE
    ? SIMULATION_CALIBRATION
    : REAL_CALIBRATION;

constexpr bool ADC_CALIBRATION_CONFIRMED =
  ACTIVE_CALIBRATION.confirmed;

// ==========================================
// CALIBRAZIONE POMPA
// ==========================================

struct PumpCalibration {

  int measuredVolumeMl;
  unsigned long measurementDurationMs;

  bool confirmed;
};

// Portata virtuale: 15 ml in 3000 ms
constexpr PumpCalibration SIMULATED_PUMP_CALIBRATION = {
  15,
  3000,
  true
};

// Pompa reale non ancora calibrata
constexpr PumpCalibration REAL_PUMP_CALIBRATION = {
  0,
  0,
  false
};

constexpr PumpCalibration ACTIVE_PUMP_CALIBRATION =
  SIMULATION_MODE
    ? SIMULATED_PUMP_CALIBRATION
    : REAL_PUMP_CALIBRATION;

// ==========================================
// FILTRAGGIO
// ==========================================

constexpr int SENSOR_SAMPLES = 16;

constexpr int ADC_SPAN =
  ACTIVE_CALIBRATION.wetAdc >
  ACTIVE_CALIBRATION.dryAdc
    ? ACTIVE_CALIBRATION.wetAdc -
      ACTIVE_CALIBRATION.dryAdc
    : ACTIVE_CALIBRATION.dryAdc -
      ACTIVE_CALIBRATION.wetAdc;

constexpr int ADC_EDGE_MARGIN =
  ADC_SPAN / 100;

constexpr int HUMIDITY_DEADBAND = 2;

// ==========================================
// SOGLIE UMIDITA
// ==========================================

constexpr int DEFAULT_HUMIDITY_THRESHOLD =
  DEFAULT_ACTIVE_PROFILE.minHumidity;

constexpr int DEFAULT_HUMIDITY_TARGET =
  DEFAULT_ACTIVE_PROFILE.targetHumidity;

// ==========================================
// QUANTITA D'ACQUA
// ==========================================

constexpr int DEFAULT_DOSE_ML =
  ACTIVE_POT.doseOverrideMl > 0
    ? ACTIVE_POT.doseOverrideMl
    : DEFAULT_ACTIVE_PROFILE.doseMl;

constexpr int DEFAULT_MAX_WATER_ML =
  ACTIVE_POT.maxWaterOverrideMl > 0
    ? ACTIVE_POT.maxWaterOverrideMl
    : DEFAULT_ACTIVE_PROFILE.maxDailyWaterMl;

// ==========================================
// TEMPORIZZAZIONI
// ==========================================

constexpr unsigned long UPDATE_INTERVAL_MS = 200;

// Timeout software provvisorio per simulazione
constexpr unsigned long PUMP_MAX_RUN_MS = 5000;

constexpr unsigned long ABSORPTION_TIME_MS =
  SIMULATION_MODE
    ? 10000UL
    : DEFAULT_ACTIVE_PROFILE.absorptionMinutes * 60000UL;

constexpr unsigned long MIN_PUMP_INTERVAL_MS =
  SIMULATION_MODE
    ? 15000UL
    : DEFAULT_ACTIVE_PROFILE.minWateringIntervalHours
      * 3600000UL;

constexpr unsigned long WATER_BUDGET_WINDOW_MS =
  SIMULATION_MODE
    ? 120000UL
    : 86400000UL;

// ==========================================
// SICUREZZA
// ==========================================

constexpr int MAX_DOSES_PER_CYCLE = 3;

constexpr int REQUIRED_DRY_SAMPLES = 3;

constexpr int MIN_HUMIDITY_INCREASE = 2;

constexpr int MAX_INEFFECTIVE_DOSES = 2;

// ==========================================
// DIAGNOSTICA
// ==========================================

constexpr bool TEST_SENSOR_FAULT = false;

constexpr unsigned long TEST_SENSOR_FAULT_AFTER_MS =
  2500UL;

// ==========================================
// VALIDAZIONE CONFIGURAZIONE
// ==========================================

static_assert(
  DEFAULT_HUMIDITY_THRESHOLD >= 0 &&
  DEFAULT_HUMIDITY_TARGET <= 100 &&
  DEFAULT_HUMIDITY_THRESHOLD < DEFAULT_HUMIDITY_TARGET,
  "Soglie umidita non valide"
);

static_assert(
  DEFAULT_DOSE_ML > 0 &&
  DEFAULT_MAX_WATER_ML >= DEFAULT_DOSE_ML,
  "Configurazione acqua non valida"
);

static_assert(
  ADC_SPAN > ADC_EDGE_MARGIN * 2,
  "Calibrazione ADC non valida"
);

static_assert(
  ACTIVE_CALIBRATION.minValidAdc >= 0 &&
  ACTIVE_CALIBRATION.maxValidAdc <= ADC_FULL_SCALE &&
  ACTIVE_CALIBRATION.minValidAdc <
    ACTIVE_CALIBRATION.maxValidAdc,
  "Limiti ADC non validi"
);

static_assert(
  ACTIVE_CALIBRATION.dryAdc >=
    ACTIVE_CALIBRATION.minValidAdc &&
  ACTIVE_CALIBRATION.dryAdc <=
    ACTIVE_CALIBRATION.maxValidAdc &&
  ACTIVE_CALIBRATION.wetAdc >=
    ACTIVE_CALIBRATION.minValidAdc &&
  ACTIVE_CALIBRATION.wetAdc <=
    ACTIVE_CALIBRATION.maxValidAdc,
  "Calibrazione fuori dai limiti ADC"
);

static_assert(
  !ACTIVE_PUMP_CALIBRATION.confirmed ||
  (
    ACTIVE_PUMP_CALIBRATION.measuredVolumeMl > 0 &&
    ACTIVE_PUMP_CALIBRATION.measurementDurationMs > 0
  ),
  "Calibrazione pompa non valida"
);

static_assert(
  PUMP_MAX_RUN_MS > 0,
  "Timeout pompa non valido"
);

// I profili selezionabili via app sono limitati alla simulazione.
static PlantProfile ACTIVE_PROFILE = DEFAULT_ACTIVE_PROFILE;
inline int doseMl() {
  return ACTIVE_POT.doseOverrideMl > 0 ? ACTIVE_POT.doseOverrideMl : ACTIVE_PROFILE.doseMl;
}
inline int waterLimitMl() {
  return ACTIVE_POT.maxWaterOverrideMl > 0 ? ACTIVE_POT.maxWaterOverrideMl : ACTIVE_PROFILE.maxDailyWaterMl;
}
