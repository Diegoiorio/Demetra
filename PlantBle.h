#pragma once
#include "BleState.h"
#if defined(ARDUINO_ARCH_ESP32)
#include <BLEDevice.h>
#include <atomic>
#else
#include <ArduinoBLE.h>
#endif

namespace PlantBle {
  constexpr char SERVICE[] = "da372001-85f9-41e6-b064-a38741fe14dc";
  constexpr char STATE[]   = "da372002-85f9-41e6-b064-a38741fe14dc";
  constexpr char SELECT[]  = "da372003-85f9-41e6-b064-a38741fe14dc";
  static bool ready = false;
  static bool accepted = false;
  static unsigned long lastState = 0;

#if defined(ARDUINO_ARCH_ESP32)
  static BLECharacteristic* state;
  struct Request { ProfileStore::Command cmd; };
  static QueueHandle_t pending;
  static std::atomic<bool> restart{false};
  class Selection : public BLECharacteristicCallbacks {
    void onWrite(BLECharacteristic* c) override {
      auto value = c->getValue();
      if(value.length()!=sizeof(ProfileStore::Command)) return;
      Request r{};
      memcpy(&r.cmd,value.c_str(),value.length());
      xQueueOverwrite(pending,&r);
    }
  };
  class Connections : public BLEServerCallbacks {
    void onDisconnect(BLEServer*) override {
      xQueueReset(pending);
      restart.store(true);
    }
  };
  inline bool start(BleState initial) {
    pending=xQueueCreate(1,sizeof(Request));
    if(!pending) return false;
    BLEDevice::init("Demetra");
    auto server = BLEDevice::createServer();
    server->setCallbacks(new Connections());
    auto service = server->createService(SERVICE);
    state = service->createCharacteristic(STATE,BLECharacteristic::PROPERTY_READ);
    auto select = service->createCharacteristic(SELECT,BLECharacteristic::PROPERTY_WRITE);
    select->setCallbacks(new Selection());
    state->setValue(initial.bytes,sizeof initial.bytes);
    service->start();
    auto ad = BLEDevice::getAdvertising();
    ad->addServiceUUID(SERVICE);
    ad->setScanResponse(true);
    ad->start();
    return true;
  }
  inline int receive(ProfileStore::Command& cmd) {
    if (restart.exchange(false)) BLEDevice::startAdvertising();
    Request r{};
    if(!xQueueReceive(pending,&r,0)) return 0;
    cmd=r.cmd;
    return sizeof(cmd);
  }
  inline void publish(BleState data) { state->setValue(data.bytes,sizeof data.bytes); }
#else
  static BLEService service(SERVICE);
  static BLECharacteristic state(STATE,BLERead,sizeof(BleState));
  static BLECharacteristic selection(SELECT,BLEWrite,sizeof(ProfileStore::Command));
  inline bool start(BleState initial) {
    if (!BLE.begin()) return false;
    BLE.setLocalName("Demetra");
    BLE.setDeviceName("Demetra");
    BLE.setAdvertisedService(service);
    service.addCharacteristic(state);
    service.addCharacteristic(selection);
    state.writeValue(initial.bytes,sizeof initial.bytes);
    BLE.addService(service);
    return BLE.advertise();
  }
  inline int receive(ProfileStore::Command& cmd) {
    BLE.poll();
    if(!selection.written()) return 0;
    int n=selection.valueLength();
    if(n!=sizeof(cmd)) return 0;
    memcpy(&cmd,selection.value(),n);
    return n;
  }
  inline void publish(BleState data) { state.writeValue(data.bytes,sizeof data.bytes); }
#endif

  inline const char* diagnostic() {
    if (!SIMULATION_MODE) return "Bluetooth LE disabilitato";
    return ready ? "Bluetooth LE Demetra attivo" : "Bluetooth LE non disponibile";
  }

  inline void begin() {
    if (!SIMULATION_MODE) return;
    ready = start(encodeBleState(-1,0,"Avvio sicuro",false));
    Serial.println(diagnostic());
  }

  inline void poll(Irrigation& ir, StartupSafety& safety, MoistureSensor& sensor) {
    static unsigned long lastPoll=0;
    if (!ready || millis()-lastPoll<20) return;
    lastPoll=millis();
    ProfileStore::Command cmd{};
    int n=receive(cmd);
    if (n) {
      accepted = safety.isArmed() && sensor.isValid() && ir.selectProfile(cmd);
    } else if (millis()-lastState<200) return;
    lastState=millis();
    const char* status=ir.getError()[0] ? ir.getError() : safety.getStatus();
    publish(encodeBleState(sensor.getHumidity(),ir.getWaterUsedMl(),
                           status ? status : ir.getStatus(),accepted));
  }
}
