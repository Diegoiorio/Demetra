#pragma once
#include "WifiLocal.h"
#if defined(ARDUINO_ARCH_ESP32)
#include <WiFi.h>
#include <WiFiUdp.h>
#else
#include <WiFiS3.h>
#endif

namespace PlantWifi {
  static WiFiUDP udp;
  static bool ready = false;
  static unsigned long lastPoll = 0;

  inline void begin() {
    if (!SIMULATION_MODE) return;
#if defined(ARDUINO_ARCH_ESP32)
    WiFi.mode(WIFI_AP);
    bool ok = WiFi.softAP("Demetra",AP_KEY);
#else
    bool ok = WiFi.beginAP("Demetra",AP_KEY) == WL_AP_LISTENING;
#endif
    ready = ok && udp.begin(4210);
    Serial.println(ready ? "WiFi Demetra attivo" : "WiFi non disponibile");
  }

  inline void poll(Irrigation& ir, StartupSafety& safety, MoistureSensor& sensor) {
    // Evita transazioni con il modem durante una dose.
    if (!ready || ir.isDelivering() || millis()-lastPoll < 150) return;
    lastPoll = millis();
    int size = udp.parsePacket();
    if (size <= 0) return;
    char data[16] = {};
    int n = udp.read((uint8_t*)data,sizeof(data));
    if ((size!=4 && size!=10) || n!=size || memcmp(data,"DM2",3)) return;
    ProfileStore::Command cmd{};
    memcpy(&cmd,data+3,n-3);
    bool accepted = (size==4 && cmd.id=='?') ||
      (safety.isArmed() && sensor.isValid() && ir.selectProfile(cmd,size==10));
    char reply[160];
    formatState(reply,ir,safety,sensor,accepted);
    IPAddress ip = udp.remoteIP();
    uint16_t port = udp.remotePort();
    if (udp.beginPacket(ip,port)) {
      udp.write((const uint8_t*)reply,strlen(reply));
      udp.endPacket();
    }
  }
}
