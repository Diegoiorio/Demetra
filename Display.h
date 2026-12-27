#pragma once

#include <Arduino.h>
#include <Wire.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>

#include "Config.h"
#include "Irrigation.h"
#include "AnimatedDisplay.h"

class DemetraDisplay {

private:
  Adafruit_SSD1306 display;
  bool ready = false;
  AnimatedDisplay animation;

  // Formattazione del tempo
  void printDuration(
    unsigned long milliseconds,
    bool roundUp = false
  ) {

    unsigned long seconds =
      milliseconds / 1000;

    if (roundUp && milliseconds % 1000 != 0) {
      seconds++;
    }

    if (seconds < 60) {

      display.print(seconds);
      display.print("s");

    }
    else if (seconds < 3600) {

      display.print(seconds / 60);
      display.print("m");

    }
    else {

      display.print(seconds / 3600);
      display.print("h");
    }
  }

public:

  DemetraDisplay()
    : display(SCREEN_WIDTH, SCREEN_HEIGHT, &Wire, -1) {
  }

  // Inizializzazione OLED
  bool begin() {

    ready = display.begin(
      SSD1306_SWITCHCAPVCC,
      OLED_ADDRESS
    );

    if (ready) {
      animation.begin(millis());

      display.setTextColor(SSD1306_WHITE);
      display.setTextWrap(false);
    }

    return ready;
  }

  // Aggiornamento OLED
  void render(
    int humidity,
    const Irrigation& irrigation,
    const char* safetyStatus = nullptr,
    const char* safetyMessage = nullptr
  ) {

    if (!ready) {
      return;
    }

    if (ANIMATED_DISPLAY) {
      animation.render(display, humidity, irrigation, safetyStatus, safetyMessage);
      return;
    }

    display.clearDisplay();
    display.setTextSize(1);

    // INTESTAZIONE
    display.setCursor(0, 0);
    display.print("DEMETRA - ");
    display.println(ACTIVE_PROFILE.name);

    // UMIDITA
    display.setCursor(0, 17);
    display.print("Umidita: ");

    bool validHumidity =
      humidity >= 0 && humidity <= 100;

    if (validHumidity) {

      display.print(humidity);
      display.print("%");

    } else {

      display.print("--");
    }

    // BARRA GRAFICA
    display.drawRect(
      0, 27, 128, 6, SSD1306_WHITE
    );

    if (validHumidity) {

      display.fillRect(
        2, 29, humidity * 124 / 100,
        2, SSD1306_WHITE
      );
    }

    // STATO CORRENTE
    display.setCursor(0, 35);

    if (safetyStatus != nullptr) {

      display.print(safetyStatus);

    } else {

      display.print(irrigation.getStatus());
    }

    // ULTIMA IRRIGAZIONE
    display.setCursor(0, 45);
    display.print("Ult:");

    if (irrigation.hasLastWatering()) {

      printDuration(
        irrigation.getLastWateringAgeMs()
      );

    } else {

      display.print("--");
    }

    // ACQUA NELLA FINESTRA MOBILE
    display.print(" Acq:");
    display.print(irrigation.getWaterUsedMl());
    display.print("ml");

    // INFORMAZIONI CONTESTUALI
    display.setCursor(0, 56);

    const char* timerLabel =
      irrigation.getTimerLabel();

    if (safetyMessage != nullptr) {

      display.print(safetyMessage);

    }
    else if (irrigation.getError()[0] != '\0') {

      display.print(irrigation.getError());

    }
    else if (timerLabel != nullptr) {

      display.print(timerLabel);
      display.print(": ");

      printDuration(
        irrigation.getTimerRemainingMs(),
        true
      );

    }
    else {

      display.print("Min:");
      display.print(ACTIVE_PROFILE.minHumidity);

      display.print("% Ob:");
      display.print(ACTIVE_PROFILE.targetHumidity);
      display.print("%");
    }

    display.display();
  }
};
