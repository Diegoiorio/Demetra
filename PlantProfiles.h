#pragma once
struct PlantProfile {
  const char* name;
  int minHumidity, targetHumidity;
  int doseMl, absorptionMinutes;
  int minWateringIntervalHours, maxDailyWaterMl;
  int category;
};
constexpr PlantProfile DEFAULT_ACTIVE_PROFILE={"FICUS",35,60,15,20,2,100,1};
