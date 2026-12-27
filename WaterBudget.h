#pragma once

#include <Arduino.h>
#include "Config.h"

class WaterBudget {

private:
  static constexpr int CAPACITY = 24;
  int volumes[CAPACITY] = {};
  int used = 0;

  unsigned long timestamps[CAPACITY] = {};

  int head = 0;
  int count = 0;

public:

  // Rimuove le dosi scadute dalla finestra mobile
  void update() {
    unsigned long now = millis();

    while (count > 0) {

      unsigned long elapsed =
        now - timestamps[head];

      if (elapsed < WATER_BUDGET_WINDOW_MS) {
        break;
      }

      used -= volumes[head];
      head = (head + 1) % CAPACITY;
      count--;
    }
  }

  // Verifica la disponibilita per un'altra dose
  bool canWater() const {
    return count < CAPACITY && getRemainingMl() >= doseMl();
  }

  // Registra una nuova dose
  bool recordDose() {
    update();

    if (!canWater()) {
      return false;
    }

    int index = (head + count) % CAPACITY;

    timestamps[index] = millis();
    volumes[index] = doseMl();
    used += volumes[index];

    count++;

    return true;
  }

  // Acqua utilizzata nella finestra mobile
  int getUsedMl() const {
    return used;
  }

  // Budget idrico residuo
  int getRemainingMl() const {
    return used >= waterLimitMl() ? 0 : waterLimitMl() - used;
  }

  // Tempo residuo prima di poter erogare una dose
  unsigned long getWaitMs() const {

    if (canWater()) {
      return 0;
    }

    int remaining = used;
    int index = head;
    for (int i=0; i<count; ++i) {
      index = (head+i)%CAPACITY;
      remaining -= volumes[index];
      if (remaining+doseMl() <= waterLimitMl()) break;
    }
    unsigned long elapsed = millis() - timestamps[index];

    return elapsed >= WATER_BUDGET_WINDOW_MS
      ? 0
      : WATER_BUDGET_WINDOW_MS - elapsed;
  }
};
