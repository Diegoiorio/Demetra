#include <Arduino.h>

#include "Config.h"
#include "Hardware.h"
#include "MoistureSensor.h"
#include "Display.h"
#include "Pump.h"
#include "Irrigation.h"
#include "StartupSafety.h"
#include "PlantLink.h"

// ==========================================
// COMPONENTI
// ==========================================

MoistureSensor sensor;
DemetraDisplay display;
Pump pump;
Irrigation irrigation(pump);
StartupSafety safety;

// ==========================================
// TEMPORIZZAZIONE
// ==========================================

unsigned long lastUpdate = 0;

// ==========================================
// COMANDI SERIALI
// ==========================================

// Stato del comando in ricezione
char pendingCommand = '\0';
bool invalidCommand = false;

void executeCommand(char command) {

  switch (command) {

    // Abilitazione
    case 'A':
    case 'a':

      if (
        irrigation.getError()[0] == '\0' &&
        safety.arm()
      ) {

        Serial.println("Sistema abilitato");

      } else {

        Serial.println("Abilitazione rifiutata");
      }

      break;

    // Arresto manuale
    case 'S':
    case 's':

      safety.emergencyStop();
      pump.stop();

      Serial.println("STOP MANUALE ATTIVO");

      break;

    // Richiesta stato
    case '?':

      Serial.print("Scheda: ");
      Serial.println(Hardware::BOARD_NAME);

#if CONNECTION_MODE == DEMETRA_BLUETOOTH
      Serial.println(PlantBle::diagnostic());
#endif

      Serial.print("Sistema: ");

      if (irrigation.getError()[0] != '\0') {

        Serial.println(irrigation.getError());

      }
      else if (safety.isArmed()) {

        Serial.println("Abilitato");

      } else {

        Serial.println(safety.getStatus());
      }

      Serial.print("Portata: ");
      Serial.print(pump.getFlowRateMlPerSecond());
      Serial.println(" ml/s");

      break;

    default:

      Serial.println("Comando sconosciuto");

      break;
  }
}

// Lettura seriale non bloccante
void handleSerial() {

  // Limita il lavoro per ogni iterazione
  for (
    int i = 0;
    i < 16 && Serial.available() > 0;
    i++
  ) {

    char received = Serial.read();

    if (received == '\n' || received == '\r') {

      if (
        !invalidCommand &&
        pendingCommand != '\0'
      ) {

        executeCommand(pendingCommand);

      }
      else if (invalidCommand) {

        Serial.println("Comando non valido");
      }

      pendingCommand = '\0';
      invalidCommand = false;

    }
    else if (
      received != ' ' &&
      received != '\t'
    ) {

      if (pendingCommand == '\0') {

        pendingCommand = received;

      } else {

        invalidCommand = true;
      }
    }
  }
}

// ==========================================
// SETUP
// ==========================================

void setup() {

  // Inizializzazione sicura pompa
  pump.begin();

  Serial.begin(115200);

  Serial.println("-------------------------");
  Serial.println("DEMETRA v1.0 - SIM");
  Serial.print("Scheda: ");
  Serial.println(Hardware::BOARD_NAME);
  Serial.println("-------------------------");

  Serial.println("Comandi disponibili:");
  Serial.println("A = Abilita");
  Serial.println("S = Stop manuale");
  Serial.println("? = Stato sistema");

  ProfileStore::restore();
  PlantLink::begin();
  sensor.begin();

  if (!ADC_CALIBRATION_CONFIRMED) {

    Serial.println(
      "Calibrazione ADC richiesta"
    );
  }

  if (!ACTIVE_PUMP_CALIBRATION.confirmed) {

    Serial.println(
      "Calibrazione pompa richiesta"
    );
  }

  // Inizializzazione OLED
  if (
    !Hardware::beginI2C() ||
    !display.begin()
  ) {

    Serial.println(
      "Errore inizializzazione OLED"
    );
  }
}

// ==========================================
// LOOP
// ==========================================

void refreshDisplay() {
  bool ok = irrigation.getError()[0] == '\0';
  display.render(
    ANIMATED_DISPLAY ? sensor.getHumidity() : sensor.getDisplayHumidity(),
    irrigation,
    ok ? safety.getStatus() : nullptr,
    ok ? safety.getMessage() : nullptr
  );
  pump.update();
}

void loop() {

  // Controllo continuo pompa
  pump.update();

  // Comandi utente
  handleSerial();
  PlantLink::poll(irrigation,safety,sensor);

  unsigned long now = millis();

  if (now - lastUpdate < UPDATE_INTERVAL_MS) {
    if (ANIMATED_DISPLAY) refreshDisplay();
    return;
  }

  lastUpdate = now;

  // AGGIORNAMENTO SENSORE
  sensor.update();

  // CONTROLLO ABILITAZIONE
  safety.update(
    sensor.isValid(),
    irrigation.getError()[0] != '\0'
  );

  // LOGICA IRRIGAZIONE
  if (!ADC_CALIBRATION_CONFIRMED) {

    pump.stop();

  }
  else if (!sensor.isValid()) {

    irrigation.reportSensorFault(
      sensor.getDiagnostic()
    );

  }
  else if (safety.isArmed()) {

    irrigation.update(sensor.getHumidity());

  } else {

    pump.stop();
  }

  // Determinazione stato da visualizzare
  const char* safetyStatus = nullptr;

  // Gli errori hanno priorita
  if (irrigation.getError()[0] == '\0') {

    safetyStatus = safety.getStatus();
  }

  // MONITOR SERIALE
  Serial.print("ADC: ");
  Serial.print(sensor.getRawValue());

#if CONNECTION_MODE == DEMETRA_BLUETOOTH
  Serial.print(" | ");
  Serial.print(PlantBle::diagnostic());
#endif

  Serial.print(" | Umidita: ");

  if (sensor.isValid()) {

    Serial.print(sensor.getHumidity());
    Serial.print("%");

  } else {

    Serial.print("--");
  }

  Serial.print(" | Sensore: ");
  Serial.print(sensor.getDiagnostic());

  Serial.print(" | Stato: ");

  Serial.print(
    safetyStatus != nullptr
      ? safetyStatus
      : irrigation.getStatus()
  );

  Serial.print(" | Dosi: ");
  Serial.print(irrigation.getDoseCount());

  Serial.print(" | Acqua simulata: ");
  Serial.print(irrigation.getWaterUsedMl());

  Serial.print(" ml | Budget residuo: ");
  Serial.print(irrigation.getRemainingWaterMl());

  Serial.print(" ml");

  if (irrigation.getError()[0] != '\0') {

    Serial.print(" | Errore: ");
    Serial.print(irrigation.getError());
  }

  Serial.println();

  // AGGIORNAMENTO OLED
  refreshDisplay();
}
