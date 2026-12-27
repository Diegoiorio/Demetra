#pragma once
enum class PlantType {
  FICUS, POTHOS, ALOE, CUSTOM, MONST, SANSE, SPATI, ORCHID, ZAMIA, FELCE, EDERA, BASIL, MENTA, ROSMAR, SALVIA, TIMO, LAVAND, GERAN, CICLAM, PETUN, ROSA, CACTUS, CRASS
};
struct PlantProfile {
  const char* name;
  int minHumidity, targetHumidity;
  int doseMl, absorptionMinutes;
  int minWateringIntervalHours, maxDailyWaterMl;
};

// Indici persistenti e condivisi con Android. Aggiungere solo in coda.
// Valori di simulazione per un vaso piccolo, da calibrare prima dell'uso reale.
constexpr PlantProfile PLANT_PROFILES[] = {
  {"FICUS", 35, 60, 15, 20, 2, 100}, // Ficus bonsai
  {"POTHOS", 30, 55, 20, 20, 2, 120}, // Pothos
  {"ALOE", 15, 30, 10, 30, 24, 30}, // Aloe vera
  {"CUSTOM", 30, 50, 15, 20, 2, 80}, // Personalizzata
  {"MONST", 32, 56, 18, 25, 4, 100}, // Monstera
  {"SANSE", 14, 30, 10, 35, 24, 30}, // Sansevieria
  {"SPATI", 43, 65, 18, 20, 3, 110}, // Spatifillo
  {"ORCHID", 23, 45, 12, 30, 12, 48}, // Orchidea Phalaenopsis
  {"ZAMIA", 18, 36, 10, 35, 18, 40}, // Zamioculcas
  {"FELCE", 48, 68, 18, 15, 2, 120}, // Felce di Boston
  {"EDERA", 34, 55, 15, 20, 4, 90}, // Edera
  {"BASIL", 45, 65, 20, 15, 2, 120}, // Basilico
  {"MENTA", 48, 70, 20, 15, 2, 120}, // Menta
  {"ROSMAR", 20, 40, 12, 30, 10, 48}, // Rosmarino
  {"SALVIA", 23, 42, 12, 25, 8, 60}, // Salvia
  {"TIMO", 18, 36, 10, 30, 12, 40}, // Timo
  {"LAVAND", 18, 38, 12, 30, 12, 48}, // Lavanda
  {"GERAN", 28, 50, 15, 20, 5, 90}, // Geranio
  {"CICLAM", 36, 56, 12, 20, 4, 72}, // Ciclamino
  {"PETUN", 40, 62, 20, 15, 3, 120}, // Petunia
  {"ROSA", 38, 60, 18, 20, 3, 108}, // Rosa nana
  {"CACTUS", 10, 25, 8, 40, 24, 24}, // Cactus
  {"CRASS", 16, 34, 10, 35, 18, 40}, // Crassula ovata
};
constexpr int PROFILE_COUNT = sizeof(PLANT_PROFILES)/sizeof(PlantProfile);
constexpr int CUSTOM_ID = int(PlantType::CUSTOM);
