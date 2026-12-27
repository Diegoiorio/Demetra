#pragma once
#include "Config.h"
#include "Irrigation.h"
#include "StartupSafety.h"
#include "MoistureSensor.h"

inline void formatState(char (&reply)[160], Irrigation& ir, StartupSafety& safety,
                        MoistureSensor& sensor, bool accepted) {
    const char* status = ir.getError()[0] ? ir.getError() : safety.getStatus();
    auto v=ProfileStore::legacy>=0 ? ProfileStore::legacyCustom : ProfileStore::current.fields;
    snprintf(reply,sizeof(reply),"DM3|%s|%d|%d|%d|%d|%d|%s|%d|%d|%d|%d|%d|%d|%d|%d|%d|%d",
      ACTIVE_PROFILE.name,sensor.getHumidity(),ACTIVE_PROFILE.minHumidity,
      ACTIVE_PROFILE.targetHumidity,doseMl(),ir.getWaterUsedMl(),
      status ? status : ir.getStatus(),accepted?1:0,waterLimitMl(),
      v[0],v[1],v[2],v[3],v[4],v[5],ACTIVE_PROFILE.category,ProfileStore::legacy);
}

#if CONNECTION_MODE == DEMETRA_BLUETOOTH
#include "PlantBle.h"
namespace PlantLink = PlantBle;
#elif CONNECTION_MODE == DEMETRA_WIFI
#include "PlantWifi.h"
namespace PlantLink = PlantWifi;
#elif CONNECTION_MODE == DEMETRA_NONE
namespace PlantLink {
  inline void begin() {}
  inline void poll(Irrigation&,StartupSafety&,MoistureSensor&) {}
}
#else
#error "CONNECTION_MODE non valido"
#endif
