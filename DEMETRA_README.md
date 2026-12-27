# Demetra — Autoannaffiatore intelligente

> **Versione 0.4** — Vedere [README.md](README.md) per catalogo, persistenza, DM3 e configurazione attuale. Le sezioni seguenti documentano lo sviluppo precedente. Le istruzioni DM1/DM2 e il ripristino automatico del Ficus a ogni avvio sono superati.

## Android 0.2 e Bluetooth LE

In `Config.h` la riga `#define CONNECTION_MODE DEMETRA_BLUETOOTH` seleziona il Bluetooth LE. Alternative disponibili dopo ricompilazione: `DEMETRA_WIFI` per la rete locale e `DEMETRA_NONE` per escludere entrambe le connessioni. Il firmware attiva il collegamento solo in simulazione. Su UNO R4 WiFi sono installate ArduinoBLE 2.1.1 e Arduino_SpiNINA 0.0.2. Per ESP32 è previsto il backend BLE del core ESP32, ancora da verificare.

1. Caricare il firmware e controllare sul monitor seriale a 115200 baud la scritta `Bluetooth LE Demetra attivo`.
2. Installare [Demetra 0.2](android/Demetra.apk), attivare Bluetooth, aprire l'app e autorizzare i dispositivi nelle vicinanze. Su Android 8–11 autorizzare e attivare anche la posizione.
3. Selezionare Demetra nella lista dell'app. Il suffisso distingue le schede vicine. La ricerca dura 10 secondi e si può ripetere. Non serve cambiare rete Wi-Fi. Uscendo dall'app la connessione viene chiusa.
4. Verificare che l'umidità segua il potenziometro. In Monitoraggio selezionare un profilo e confrontare nome e valori con OLED e seriale. Il riavvio ripristina il profilo predefinito.

Il servizio GATT definito in `PlantBle.h` espone lo stato DM1 in lettura e riceve un byte da 0 a 3 per selezionare il profilo. L'app rilegge lo stato dopo la scrittura. **BLE senza autenticazione** per il banco prova. Un altro client vicino può leggere lo stato e cambiare il profilo simulato. Non sono disponibili comandi per avviare la pompa. Collaudo fisico da effettuare.

## Modalità Wi-Fi opzionale (introdotta in Android 0.1)

Le sezioni successive documentano la baseline simulata. Ora in simulazione la scheda apre la rete protetta `Demetra`. La password è in `WifiLocal.h`, escluso da Git. Su un nuovo checkout creare questo header con `constexpr char AP_KEY[] = "PASSWORD_PERSONALE";` sostituendo il valore con una password privata di 16 caratteri. Chi accede alla rete può cambiare profilo. Nessun comando di avvio pompa è esposto.

Caricare il firmware, installare [Demetra.apk](android/Demetra.apk) su Android 8 o successivo, collegarsi alla rete anche senza Internet e riaprire l'app. Il telefono interroga 192.168.4.1 via UDP sulla porta 4210. `DM1?` legge lo stato, `DM10` fino a `DM13` selezionano nell'ordine Ficus, Pothos, Aloe e Custom. Durante l'erogazione la scheda sospende le risposte. Il cambio richiede monitoraggio, sensore valido e abilitazione. Il profilo torna a SELECTED_PLANT al riavvio. Il registro conserva volume e orario di ciascuna dose (16 posizioni) anche cambiando profilo nella stessa sessione.

Per ricostruire l'APK di prova eseguire `android/build.ps1 -Tools <build-tools-35> -Platform <android-35> -Jdk <jdk17>` con percorsi assoluti. Lo script usa direttamente gli strumenti SDK e conserva la chiave di test in `~/.android/demetra-debug.jks`. I percorsi predefiniti in TEMP possono essere eliminati da Windows. Verificati firma APK, compilazione UNO R4 e test locali del budget misto. Da collaudare connessione fisica e target ESP32.

**Versione di riferimento:** `v1.0.0-sim` (milestone proposta)  
**Data:** 27 dicembre 2026  
**Responsabile:** Diego Iorio  
**Stato:** prototipo con sensore e pompa simulati, collaudato dall'utente su Arduino UNO R4 WiFi; integrazione fisica da eseguire.

## 1. Scopo e perimetro del documento

Questo README è la documentazione tecnica e il punto di ripartenza di Demetra. Va collocato nella root del repository e utilizzato anche come contesto per Codex o altri assistenti di sviluppo.

Raccoglie le decisioni della specifica iniziale `Specifica_progetto_autoannaffiatore_v1.0.docx`, dell'inventario `Inventario_componenti.txt` e dei passaggi di sviluppo fino allo Step 16. In caso di differenza, descrive l'implementazione simulata più recente e distingue esplicitamente le funzioni future. Non sostituisce il codice: il repository effettivo è la fonte per verificare le firme, le costanti, le versioni e i comportamenti implementati.

**Limite di verifica:** questo documento è ricostruito dal codice scambiato in conversazione e dalle conferme di collaudo di Diego. Il repository locale di VS Code non è stato ispezionato direttamente; non sono stati eseguiti build o test indipendenti in questo ambiente. Il tag Git proposto non è stato verificato. Prima di apportare modifiche, Codex deve leggere il repository e confrontarlo con questo README.

### 1.1 Obiettivo del prodotto

Realizzare un autoannaffiatore riutilizzabile per piante in vaso, inizialmente un bonsai Ficus da interno in un vaso di circa 15 cm di diametro e 10 cm di profondità. Il sistema misura una grandezza correlata all'umidità del substrato, valuta se irrigare, somministra dosi d'acqua controllate e visualizza lo stato su un piccolo OLED. Non utilizza un calendario di annaffiatura fisso: l'irrigazione è guidata dalle misure e limitata da vincoli di sicurezza.

Obiettivi principali:

- Firmware Arduino C++ modulare, con responsabilità separate.
- Profili pianta e vaso configurabili; calibrazioni indipendenti per sonda e pompa.
- Irrigazione a dosi, temporizzata e non bloccante, con isteresi e attesa di assorbimento.
- Budget idrico su finestra mobile e limiti per ciclo, per ridurre il rischio di irrigazione eccessiva.
- Diagnostica e avvio in sicurezza; attuatore fisico disabilitato finché non è collaudato.
- Portabilità futura fra UNO R4 WiFi ed ESP32 classico; un solo sorgente, binari distinti.
- Evoluzione incrementale: configurazione hard-coded in V1, configurazione locale in V2, Wi-Fi in V3, adattamento controllato in V4.

### 1.2 Stato reale delle funzionalità

| Funzionalità | Stato al termine della fase simulata |
|---|---|
| UNO R4 WiFi, caricamento e comunicazione seriale | Operativo, confermato dall'utente |
| Display OLED I²C | Operativo, indirizzo rilevato `0x3C` |
| Sensore simulato (potenziometro) e filtraggio | Operativo, calibrazione ADC misurata |
| Pompa simulata (LED) e durata in funzione dei ml | Implementato; utente ha confermato il funzionamento nelle prove del progetto |
| Macchina a stati, limiti, profili, budget mobile | Implementati; prove del budget e del limite dosi confermate |
| Guasto sensore simulato e spegnimento | Implementati; utente ha confermato il funzionamento dello step |
| Avvio automatico/manuale e stop seriale | Implementati; collaudo finale confermato dall'utente |
| Compatibilità ESP32 | Predisposta nel sorgente, NON compilata/collaudata in questa fase |
| Sensore capacitivo, MOSFET, pompa, batterie | Non integrati in questa fase |
| Calibrazione reale e valori agronomici | Non validati |
| Irrigazione reale | Intenzionalmente disabilitata |
| Persistenza budget/ora, autonomia, prodotto permanente | Non implementati/collaudati |

Non considerare `v1.0.0-sim` una release V1 pronta all'uso incustodito. È una baseline software verificata funzionalmente con LED e potenziometro.

## 2. Ambiente di sviluppo

- Windows, Visual Studio Code, estensione **Arduino Maker Workshop** (`TheLastOutpostWorkshop.arduino-maker-workshop`).
- Scheda attuale: Arduino UNO R4 WiFi, ABX00087; target Arduino CLI `arduino:renesas_uno:unor4wifi`. Il log iniziale riportava il core Renesas UNO `1.6.0`; verificare la versione installata prima di riprodurre le build.
- Target futuro: ESP32 WROOM classico, ELEGOO USB-C; FQBN generico `esp32:esp32:esp32` da confermare in base alla scheda reale. Non confondere l'ESP32-S3 usato come coprocessore Wi-Fi all'interno di UNO R4 con la scheda ESP32 esterna.
- Formato sketch: cartella `Demetra/` contenente `Demetra.ino`; header `.h` nella stessa directory. Non è stato utilizzato PlatformIO.
- Librerie: `Wire` (core Arduino), `Adafruit SSD1306`, `Adafruit GFX Library`, `Adafruit BusIO`. Le versioni delle librerie non sono state registrate: rilevarle per ottenere una build riproducibile.
- Baud seriale: `115200`. Monitor seriale di Microsoft (`ms-vscode.vscode-serial-monitor`) utilizzato con Arduino Maker Workshop. In VS Code: `Ctrl+Shift+P` → `Focus on Serial Monitor View` → porta COM corretta → 115200 baud → terminatore LF o CRLF → Start Monitoring. Chiudere il monitor se occupa la porta durante l'upload.

Se si usa Arduino CLI autonomamente (installato e configurato nello stesso ambiente delle librerie), esempio:

```powershell
arduino-cli compile --fqbn arduino:renesas_uno:unor4wifi .
arduino-cli upload -p COMx --fqbn arduino:renesas_uno:unor4wifi .
```

Sostituire `COMx` con la porta effettiva. Eseguire dalla directory dello sketch `Demetra/`. Non dare per scontato che l'arduino-cli integrato nell'estensione sia nel PATH. La compilazione per ESP32 va eseguita dopo l'installazione del core appropriato; non effettuare upload su una scheda non identificata.

## 3. Hardware e cablaggi

### 3.1 Configurazione simulata verificata

| Componente | Provenienza | Collegamenti / note |
|---|---|---|
| Arduino UNO R4 WiFi | Posseduto | Alimentazione USB-C dati dal computer |
| OLED ELEGOO 0,96″ I²C, 128×64 blu/giallo | Posseduto | GND → GND, VCC → 5 V, SDA → A4, SCL → A5; modulo dichiarato 3–5 V |
| Breadboard 830 punti | Kit 2 (anche Kit 1) | Verificare rail eventualmente interrotte e continuità |
| Trimmer `104` (100 kΩ nominali) | Kit 2 | Misurati circa 86,3 kΩ tra estremi; simula la sonda |
| LED verde | Kit 2 | Simula pompa, non è la pompa reale |
| Resistenza 680 Ω | Kit 2 | In serie al LED, D8 → resistenza → anodo LED, catodo → GND |
| Jumper M-M/M-F | Kit 2 | Collegamenti a bassa tensione |

Il progetto iniziale prevedeva un trimmer `103` da 10 kΩ, non disponibile. È stato provato un componente ritenuto `102` con misura incoerente e poi scelto il `104`, verificato con multimetro. Il valore più alto del trimmer può aumentare la sensibilità alle letture analogiche instabili; il filtro software ha funzionato nella prova dell'utente.

Numerazione del trimmer triangolare **visto dal lato dei piedini**, con il piedino isolato in basso:

```text
          1       3
              2
```

- Pin 1 (estremo) → 3,3 V (arancione).
- Pin 2 (cursore) → A0 (verde).
- Pin 3 (estremo) → GND (nero).
- Verificati gli estremi 1–3 e il cursore 2 con misure ruotando la vite; a metà corsa le resistenze parziali misurate non sommavano perfettamente al totale, quindi non assumere precisione metrologica.
- Letture ADC osservate: minimo 0, posizione intermedia 338, massimo 722 (10 bit). Usare 722 come massimo di riferimento per **questo circuito simulato**, non per il sensore reale.

Scollegare sempre USB e batterie prima di cambiare collegamenti. Non usare pin 5 V o GPIO per alimentare motori.

### 3.2 Componenti per la seconda fase (ordinati nella specifica)

| Componente | Quantità ordinata / uso | Nota |
|---|---|---|
| Sensore capacitivo Hailege | 5 / usarne 1 | AO analogica; alimentazione dichiarata 3,3–5,5 V; identificare pin e misurare uscita |
| Pompa sommersa RUNCCI-YUN DC 3–5 V e tubo | 3 / usarne 1 | Corrente commerciale 100–200 mA non verificata; caratterizzare spunto, portata e corrente |
| MOSFET IRLZ44N TO-220 | 12 / usarne 1 | N-channel, 55 V; pilotaggio UNO R4 a 5 V, non garantito con gate 3,3 V |
| Portapile KUOQIY 3×AA con interruttore | 6 / usarne 1 | 4,5 V nominali con tre pile alcaline; dedicate alla pompa |
| ELEGOO ESP32 WROOM USB-C | 3 / usarne 1 in futuro | GPIO 3,3 V; migrazione solo dopo verifica hardware e firmware |
| Rg 1 kΩ + Rpd 100 kΩ | Kit 2, uno ciascuno | Resistenza serie gate e pull-down gate-source |
| Diodo Schottky 1N5819 | Kit 2, uno | Flyback, 1 A / 40 V nominali da verificare rispetto alla pompa reale |
| Condensatore 100 nF (104) + 470 µF 16 V | Kit 2, uno ciascuno | Disaccoppiamento rail pompa, elettrolitico polarizzato |

Altri: multimetro, tre pile AA, cavo USB, contenitore/serbatoio, recipiente graduato, tubo e supporti. Il motorino DC presente nel Kit 2 non è una pompa. Non sostituire i componenti di potenza con dispositivi sconosciuti scegliendoli in base alla sola marcatura o corrente massima assoluta.

Inventario di riferimento:

- K1: BINGHE Electronics Fun Kit, ASIN B0F1CFPHP7.
- K2: assortimento 1780 pezzi, ASIN B0GWD7W58T. Parte del catalogo deriva da immagini di un assortimento corrispondente; identificare e verificare fisicamente i componenti, specialmente pinout e rating.
- Il file `Inventario_componenti.txt` è il riferimento completo per ricambi e prove di banco.

### 3.3 Schema elettrico reale proposto (non ancora collaudato)

```text
      UNO R4 WiFi (USB)                  Stadio pompa (3 x AA)
      -----------------                  ----------------------
      3V3 ------ VCC sensore                    BAT+ 4,5 V
      A0  <----- AO sensore                         |
      GND ------ GND sensore            +-----------+-----------+
                                        |           |           |
      5V  ------ VCC OLED              C1 470uF    POMPA       K | D1
      A4  ------ SDA OLED              C2 100nF      |           | 1N5819
      A5  ------ SCL OLED              parallelo     +-----------+ A
      GND ------ GND OLED                |           |
                                         GND          D
                                                Q1 IRLZ44N
      D8 --[ Rg 1k ]--+------ Gate G                  S
                      |                               |
                  [ Rpd 100k ]                        GND
                      |                               |
                     GND                 BAT- --------+ GND comune
```

- Le masse sono comuni; le alimentazioni positive devono rimanere separate. I 3×AA alimentano **solo** la pompa. Non collegare BAT+ a VIN, 5 V o 3,3 V della scheda. V1: controller alimentato via USB, non tramite le pile della pompa.
- D1 catodo (banda) a BAT+, anodo al drain; il diodo è in parallelo alla pompa, polarizzato inversamente durante il funzionamento normale.
- C1 e C2 entrambi tra BAT+ e GND; C1 con negativo a GND. Il ceramico è **100 nF**, non 1000 nF; l'elettrolitico è **470 µF**, non 470 pF.
- IRLZ44N tipico TO-220: G-D-S guardandolo frontalmente con marcatura e terminali verso il basso; aletta drain. Verificare datasheet e marcatura. Non collegare la pompa direttamente al GPIO. Limite per pin UNO R4 indicato nel documento: 8 mA; il GPIO del controller comanda solamente il gate attraverso Rg.
- Pull-down necessario anche durante avvio/reset e quando il GPIO è flottante. Verificare assenza di accensioni spurie sulla pompa prima di qualsiasi uso.
- Misurare corrente della pompa in serie con multimetro correttamente configurato (mai in parallelo ai poli nella modalità corrente); verificare spunto, cadute di tensione, diodo, temperatura MOSFET e capacità di alimentazione. Non far funzionare la pompa a secco. Usare collegamenti di potenza appropriati e affidabili, non assumere che la breadboard possa sopportare qualsiasi corrente.
- Serbatoio sotto la quota dell'uscita del tubo; prova antisifone a pompa spenta; elettronica asciutta; non immergere il circuito della sonda.
- Alimentazione completa a batteria, protezioni e involucro sono ancora da progettare. Niente rete elettrica esposta.

### 3.4 Mappatura HAL

| Funzione | UNO R4 WiFi | ESP32 WROOM classico |
|---|---|---|
| ADC sensore | A0 | GPIO34 (ADC1, ingresso) |
| Gate/LED attivo HIGH | D8 | GPIO25 |
| I²C SDA / SCL | A4 / A5 | GPIO21 / GPIO22 |
| Alimentazione sonda | 3,3 V | 3,3 V |
| OLED | 5 V (modulo dichiarato 3–5 V) | 3,3 V, inclusi pull-up I²C |
| Risoluzione ADC | 10 bit | 12 bit, attenuazione `ADC_11db` |
| Logica GPIO | 5 V | 3,3 V |

ESP32: ADC da calibrare indipendentemente; l'intervallo teorico 0–4095 non è una misura calibrata e l'ADC può saturare prima di 3,3 V. Non introdurre 5 V sugli ingressi. IRLZ44N ha RDS(on) specificata a VGS 4,5 V, non garanzia a 3,3 V: prima della migrazione misurare VGS, VDS, corrente e temperatura e, se necessario, adottare un driver o MOSFET specificato per gate 3,3 V. Il firmware ESP32 è una predisposizione, non un'autorizzazione a trasferire i collegamenti UNO invariati.

## 4. Architettura software

```text
Demetra/
├── Demetra.ino           # Setup, loop, orchestrazione e console seriale
├── Config.h              # Configurazione, calibrazioni, costanti, validazione
├── Hardware.h            # HAL: pin e API specifiche della scheda
├── PlantProfiles.h       # Profili botanici di partenza
├── MoistureSensor.h      # Lettura ADC, filtro, calibrazione, diagnostica
├── Pump.h                # Attuatore, conversione ml → tempo, timeout
├── WaterBudget.h         # Finestra idrica mobile (buffer circolare in RAM)
├── Irrigation.h          # Macchina a stati, soglie, dosi e protezioni
├── StartupSafety.h       # Autorizzazione di avvio e stop manuale
└── Display.h             # Rendering OLED in sola lettura
```

`Storage.h` era previsto nella specifica, ma non è stato implementato in questa baseline. Classi implementate prevalentemente nei rispettivi header (`#pragma once`). Non è necessario introdurre `.cpp` separati soltanto per ragioni estetiche; refactoring eventuale dopo test di regressione.

```mermaid
flowchart TD
  C[Config.h / PlantProfiles.h] --> M[MoistureSensor]
  C --> P[Pump]
  C --> I[Irrigation]
  C --> W[WaterBudget]
  H[Hardware HAL] --> M
  H --> P
  D[Demetra.ino] --> M
  D --> S[StartupSafety]
  D --> I
  D --> V[DemetraDisplay]
  D --> P
  M --> S
  M --> I
  I --> P
  I --> W
  I --> V
```

### 4.1 Responsabilità e API

| Modulo | API / responsabilità principali |
|---|---|
| `Hardware.h` | Namespace `Hardware`; `BOARD_NAME`, `IS_UNO_R4`, `SENSOR_PIN`, `PUMP_PIN`, `SDA_PIN`, `SCL_PIN`, `ADC_RESOLUTION`; `beginI2C()`, `beginSensor()`, `readMoisture()`, `beginPump()`, `setPumpOutput(bool)` |
| `PlantProfiles.h` | `PlantType`, `PlantProfile`, `PLANT_PROFILES[]`; FICUS, POTHOS, ALOE, CUSTOM |
| `Config.h` | `ACTIVE_PROFILE`, `ACTIVE_POT`, `SensorCalibration`, `PumpCalibration`, soglie, budget, tempi, validazioni `static_assert` |
| `MoistureSensor.h` | Classe `MoistureSensor`, `begin()`, `update()`, `isValid()`, `getDiagnostic()`, `getRawValue()`, `getHumidity()`, `getDisplayHumidity()`; `SensorStatus` |
| `Pump.h` | Classe `Pump`, `begin()`, `startDose(int ml)`, `stop()`, `update()`, `isActive()`, `getFlowRateMlPerSecond()`, `calculateDurationMs(int)`, `getDurationMs()`, `getRemainingMs()` |
| `WaterBudget.h` | Classe `WaterBudget`, `update()`, `canWater()`, `recordDose()`, `getUsedMl()`, `getRemainingMl()`, `getWaitMs()` |
| `Irrigation.h` | Classe `Irrigation(Pump&)`, `update(int humidity)`, `reportSensorFault(const char*)`, `getStatus()`, `getError()`, `getDoseCount()`, `getWaterUsedMl()`, `getRemainingWaterMl()`, `hasLastWatering()`, `getLastWateringAgeMs()`, `getTimerLabel()`, `getTimerRemainingMs()` |
| `StartupSafety.h` | Classe `StartupSafety`, `update(bool sensorValid, bool irrigationError)`, `arm()`, `emergencyStop()`, `isArmed()`, `getStatus()`, `getMessage()` |
| `Display.h` | Classe `DemetraDisplay`, `begin()`, `render(int, const Irrigation&, const char* safetyStatus = nullptr, const char* safetyMessage = nullptr)`; nessuna decisione idrica |
| `Demetra.ino` | `setup()`, `loop()`, `executeCommand(char)`, `handleSerial()`; inizializzazione, orchestrazione e protocollo seriale |

Il motore di irrigazione usa i valori filtrati del sensore, non quelli stabilizzati per il display. Il modulo pompa riceve ml, non secondi. Il budget registra una dose intera all'avvio autorizzato; non dipende dal rendering. L'HAL isola il resto del codice dai pin e dalle API specifiche.

### 4.2 Setup e loop

1. `pump.begin()` imposta l'uscita bassa.
2. Inizializza seriale, sensore e I²C/OLED. Un problema OLED viene segnalato; il loop è progettato per poter funzionare senza display, ma il caso headless richiede un test dedicato.
3. Ogni iterazione: `pump.update()`, `handleSerial()`; il comando manuale S spegne l'uscita immediatamente quando elaborato.
4. Circa ogni 200 ms: `sensor.update()`, `safety.update()`, validazione della misura e dell'abilitazione.
5. Se ADC non calibrato, pompa OFF; altrimenti se sensore invalido, `reportSensorFault()`; se abilitato, `irrigation.update()`; altrimenti pompa OFF.
6. Pubblica il monitor seriale, aggiorna OLED, richiama `pump.update()`.

Non usare `delay()` nel loop operativo. Le differenze temporali si calcolano come `millis() - startedAt` su `unsigned long`, così i confronti sugli intervalli brevi rimangono validi al rollover. Il timeout attuale è software e dipende dall'esecuzione di `pump.update()`: non garantisce lo spegnimento se il firmware si blocca in un'API. Prima di un utilizzo reale autonomo valutare timeout delle comunicazioni, watchdog e protezioni hardware.

## 5. Configurazioni attuali

### 5.1 Profili pianta

I seguenti valori sono **provvisori/dimostrativi**, coerenti solo qualitativamente con le differenti esigenze delle specie; non sono statistiche agronomiche validate. Non confondere umidità relativa del terreno con umidità ambientale o contenuto idrico volumetrico assoluto.

| Profilo | Min % | Target % | Dose ml | Assorbimento min | Intervallo minimo h | Budget ml/24 h |
|---|---:|---:|---:|---:|---:|---:|
| FICUS | 35 | 60 | 15 | 20 | 2 | 100 |
| POTHOS | 30 | 55 | 20 | 20 | 2 | 120 |
| ALOE | 15 | 30 | 10 | 30 | 24 | 30 |
| CUSTOM | 30 | 50 | 15 | 20 | 2 | 80 |

La distinzione tra specie è significativa; i valori numerici esatti, dosi, intervalli e budget devono essere confermati empiricamente in funzione di substrato, vaso, temperatura, luce, ambiente, drenaggio e pianta. Un vaso di bonsai può asciugarsi diversamente da un normale vaso da appartamento. Non utilizzare valori di umidità dell'aria trovati nelle schede botaniche come soglie del sensore nel terreno.

### 5.2 Configurazione vaso (override)

```cpp
constexpr PlantType SELECTED_PLANT = PlantType::FICUS;
constexpr PotProfile ACTIVE_POT = {
  15,                 // Diametro vaso (cm)
  10,                 // Profondita vaso (cm)
  "Non identificato", // Tipo substrato
  0,                  // Dose personalizzata (ml)
  0                   // Budget personalizzato (ml)
};
```

Per gli ultimi due campi: `0` significa ereditare il valore del profilo pianta; un numero positivo lo sovrascrive. Non significa erogare 0 ml. Diametro, profondità e substrato sono metadati descrittivi nella V1 simulata: non influiscono ancora automaticamente sulla dose. Per testare il budget è stato temporaneamente usato un override di 30 ml; ripristinare `0` dopo i test.

### 5.3 Valori di simulazione e modalità reale prevista

| Costante / impostazione | Baseline simulata / valore previsto |
|---|---|
| `SIMULATION_MODE` | `true` (reale disabilitato) |
| `SIMULATION_AUTO_ARM` in `StartupSafety.h` | `true` di default, `false` per il test manuale |
| `STARTUP_VALID_SAMPLES` | 3 |
| `UPDATE_INTERVAL_MS` | 200 ms |
| `SENSOR_SAMPLES` | 16 letture mediate |
| `HUMIDITY_DEADBAND` | 2 punti percentuali; solo display |
| `ADC_EDGE_MARGIN` | 1% dello span ADC, divisione intera; UNO simulato 7 conteggi |
| `REQUIRED_DRY_SAMPLES` | 3 letture filtrate consecutive sotto la soglia |
| `ABSORPTION_TIME_MS` | 10.000 ms in simulazione, altrimenti minuti profilo × 60.000 |
| `MIN_PUMP_INTERVAL_MS` | 15.000 ms in simulazione, altrimenti ore profilo × 3.600.000 |
| `WATER_BUDGET_WINDOW_MS` | 120.000 ms in simulazione, 86.400.000 ms (24 ore) previsto per il reale |
| `MAX_DOSES_PER_CYCLE` | 3 |
| `MIN_HUMIDITY_INCREASE` | 2 punti percentuali |
| `MAX_INEFFECTIVE_DOSES` | 2 consecutive |
| `PUMP_MAX_RUN_MS` | 5.000 ms, limite provvisorio per simulazione; rivedere con pompa reale |
| `TEST_SENSOR_FAULT` | `false` di default; `true` solo per il collaudo |
| `TEST_SENSOR_FAULT_AFTER_MS` | 2.500 ms dall'inizializzazione sensore |

Verificare nel repository che i flag temporanei siano stati ripristinati: Ficus, override vaso `0, 0`, `SIMULATION_MODE = true`, `SIMULATION_AUTO_ARM = true`, `TEST_SENSOR_FAULT = false`. Le validazioni compile-time controllano coerenza soglie, dose/budget, estremi ADC e calibrazione pompa. Non rimuoverle per superare una compilazione.

## 6. Funzionamento del sensore

### 6.1 Acquisizione e calibrazione

La sonda capacitiva non restituisce automaticamente una percentuale assoluta affidabile di acqua; il sistema usa una scala relativa calibrata nel substrato scelto.

Il `SensorCalibration` contiene:

```cpp
struct SensorCalibration {
  int dryAdc;
  int wetAdc;
  int minValidAdc;
  int maxValidAdc;
  bool confirmed;
};
```

| Calibrazione | dryAdc | wetAdc | Min valido | Max valido | Confermata |
|---|---:|---:|---:|---:|---|
| Potenziometro UNO R4 | 0 | 722 | 0 | 760 | Sì, simulazione |
| Potenziometro ESP32 | 0 | 4095 | 0 | 4095 | No, placeholder |
| Sensore reale | 0 | fondo scala ADC | 0 | fondo scala ADC | No, placeholder non operativo |

Il 760 per UNO R4 è un margine diagnostico scelto per la prova con potenziometro; non è il limite fisico dell'ADC né una tolleranza agronomica. La risoluzione ADC UNO è impostata a 10 bit (0–1023), quella ESP32 a 12 bit (0–4095 teorici).

Procedura software ad ogni acquisizione:

1. Media aritmetica di 16 campioni ADC attraverso l'HAL.
2. Verifica eventuale guasto simulato; se calibrazione non confermata, ritorna stato NOT_CALIBRATED; se media fuori dall'intervallo plausibile, OUT_OF_RANGE.
3. Se gli estremi sono validi, ricava la direzione (crescente o decrescente). Questo consente di gestire sonde che restituiscono ADC decrescente all'aumentare dell'umidità.
4. Applica un margine alle due estremità (1% dello span). In simulazione si ottiene circa ADC 7 come limite dello 0% e 715 come limite del 100%.
5. Mappatura lineare intera con `map`, limitata a 0–100 (`constrain`). Formula generale: `100 * (raw - dryLimit) / (wetLimit - dryLimit)`, clamp 0–100.
6. `getHumidity()` restituisce la misura filtrata relativa usata dal motore di irrigazione. `getDisplayHumidity()` restituisce il valore stabilizzato: cambia per differenze di almeno 2 punti oppure se il nuovo valore è 0% o 100%.
7. In caso di invalidità il valore percentuale è `-1`, non 0: OLED mostra `--`, la logica non deve confonderlo con terreno secco.

La banda morta di 2 punti riduce la visualizzazione oscillante, non elimina ogni possibile variazione e non va usata come unica protezione contro una lettura rumorosa o errata. L'ADC 721 avrebbe prodotto 99% con la mappatura originaria per effetto del troncamento; margine e filtro hanno risolto il problema osservato.

### 6.2 Diagnostica

`SensorStatus`: `OK`, `NOT_CALIBRATED`, `OUT_OF_RANGE`, `SIMULATED_FAULT`.

- La calibrazione non confermata blocca l'irrigazione ma lascia la lettura RAW disponibile per la diagnostica.
- Una lettura invalida con calibrazione confermata porta il motore allo stato ERROR e arresta la pompa; lo stato resta bloccato fino al riavvio nella simulazione.
- L'iniezione di guasto è una prova software con flag `TEST_SENSOR_FAULT`, esclusivamente per simulazione, a circa 2.500 ms dall'inizializzazione della sonda.
- Controlli attuali parziali: non rilevano necessariamente sonda scollegata, sensore bloccato a un valore plausibile, corto o guasto se il valore medio rimane nel range. Non promettere diagnosi certa di questi guasti; non usare un ADC flottante come prova di assenza di acqua. Aggiungere controlli coerenti con il sensore reale e prove mirate prima dell'uso operativo.

## 7. Modello della pompa e dosi

`PumpCalibration` si basa su volume misurato e durata:

```cpp
struct PumpCalibration {
  int measuredVolumeMl;
  unsigned long measurementDurationMs;
  bool confirmed;
};
```

Calibrazione simulata: `{15, 3000, true}` (5 ml/s virtuali). Quella reale è `{0, 0, false}` e non può attivare l'attuatore.

Formule:

- Portata `Q = measuredVolumeMl * 1000 / measurementDurationMs` (ml/s).
- Durata richiesta `durationMs = doseMl * measurementDurationMs / measuredVolumeMl` (ms).
- `calculateDurationMs()` usa aritmetica intera a 64 bit, divisione per difetto; rifiuta durate pari a zero, oltre il timeout o calibrazione invalida.
- `startDose(ml)` controlla modalità simulata, calibrazione ADC e pompa, assenza di dose attiva e validità della durata; poi registra il tempo di avvio e imposta l'uscita HIGH.
- `update()` spegne al raggiungimento della durata o del timeout. `stop()` porta l'uscita LOW.
- La logica di irrigazione invia la dose in ml e non ha bisogno di conoscere la portata.

| Dose (ml) | Tempo simulato | Esito |
|---:|---:|---|
| 10 | 2 s | Attivazione se le altre condizioni sono soddisfatte |
| 15 | 3 s | Idem |
| 20 | 4 s | Idem |
| 30 | 6 s | Rifiutata (timeout di 5 s) |

Il timeout 5 s è idoneo ai test virtuali, non un limite automaticamente adeguato alla pompa fisica. Definire un limite reale prudente dopo caratterizzazione. NON aumentarlo senza misure solo per far passare il codice. La dose reale sarà una **stima**: la portata cambia con tensione batteria, tubo, altezza di uscita e condizioni della pompa. Non c'è un sensore di flusso. Il budget registra in modo conservativo la dose intera anche se interrotta da un errore o stop.

## 8. Motore di irrigazione: macchina a stati

La decisione è contenuta in `Irrigation.h`. Stati:

| Stato enum | Nome OLED | Pompa |
|---|---|---|
| `MONITORING` | Monitoraggio | OFF |
| `WATERING` | Irrigazione | ON durante la dose, OFF a timeout/stop |
| `ABSORBING` | Assorbimento | OFF |
| `WAITING_LIMIT` | Attesa limite | OFF |
| `ERROR` | Errore | OFF e bloccata |

```mermaid
stateDiagram-v2
  [*] --> MONITORING
  MONITORING --> WATERING: soglia bassa e dose autorizzata
  MONITORING --> WAITING_LIMIT: budget insufficiente
  WATERING --> ABSORBING: dose terminata
  ABSORBING --> MONITORING: target raggiunto dopo assorbimento
  ABSORBING --> WATERING: target non raggiunto, limiti OK
  ABSORBING --> WAITING_LIMIT: budget insufficiente
  WAITING_LIMIT --> MONITORING: budget di nuovo disponibile
  MONITORING --> ERROR: guasto o richiesta non valida
  WATERING --> ERROR: guasto sensore
  ABSORBING --> ERROR: guasto, limite dosi o dosi inefficaci
  WAITING_LIMIT --> ERROR: guasto sensore
```

Lo stato di autorizzazione iniziale e stop manuale è gestito da `StartupSafety`, esternamente a questa macchina a stati. Il display può quindi sovrascrivere il nome dello stato di irrigazione con lo stato di sicurezza (ad esempio `Attesa ARM` oppure `Stop manuale`). In caso di errore di irrigazione il messaggio di errore ha priorità.

### 8.1 Transizioni dettagliate

**MONITORING:**

- Almeno 3 letture filtrate consecutive inferiori a `HUMIDITY_THRESHOLD` (Ficus 35%) per iniziare.
- A 35% esatti il Ficus non è considerato sotto soglia: condizione stretta `<`.
- Se l'umidità è sopra o uguale alla soglia minima, azzera il contatore delle letture secche. Se sono rispettati anche l'intervallo minimo e l'autorizzazione, apre un nuovo ciclo, azzera i contatori `doseCount` e `ineffectiveDoses` e tenta la prima dose.
- Il firmware simulato può irrigare anche se all'accensione il substrato simulato è già secco, dopo i controlli di `StartupSafety`. Non è obbligatorio passare prima sopra soglia (era un comportamento di una versione precedente, poi corretto).

**Avvio dose (`startDose`):**

1. Verifica `doseCount < MAX_DOSES_PER_CYCLE`; in caso contrario ERROR (`Limite dosi raggiunto`).
2. Verifica budget: se insufficiente, WAITING_LIMIT; non è un guasto.
3. Verifica calibrazione pompa e validità durata; ERROR se richiesta non valida.
4. Chiede a Pump di attivarsi; se rifiutata, ERROR. Registra la dose completa nel budget; se la registrazione fallisce, spegne ed entra in ERROR.
5. Memorizza umidità prima della dose, incrementa il contatore del ciclo, registra il tempo di inizio e passa a WATERING.

**WATERING:** non prosegue a pompare fino al target. La dose ha durata calcolata prima dell'avvio. Il motore attende che `pump.isActive()` sia falso e poi memorizza il completamento ed entra in ABSORBING. Un guasto al sensore viene gestito prima di questa transizione, interrompe il ciclo e porta a ERROR; la dose interrotta non è considerata una dose normale completata.

**ABSORBING:**

- Aspetta l'intero tempo di assorbimento, lasciando la pompa OFF.
- Alla fine dell'assorbimento, se umidità `>= HUMIDITY_TARGET` (Ficus 60%), torna a MONITORING senza un'altra dose.
- Se inferiore al target, aspetta anche l'intervallo minimo dall'inizio della dose precedente. In simulazione: dose Ficus 3 s + assorbimento 10 s; se ancora sotto target, attendere circa altri 2 s per rispettare l'intervallo minimo di 15 s dall'ultimo avvio. I tempi osservati possono differire leggermente per la scansione a 200 ms.
- Valuta la variazione rispetto alla misura precedente la dose: incremento inferiore a 2 punti → dose inefficace; incremento sufficiente → azzera la serie delle inefficaci.
- Due dosi inefficaci consecutive → ERROR (`Umidita non aumenta`). Altrimenti tenta altra dose. Il cap di 3 dosi resta indipendente dal budget idrico.

**WAITING_LIMIT:** pompa OFF, aspetta che nel budget sia disponibile una dose intera. Quando si libera spazio, azzera il ciclo e torna a MONITORING. Non riprende ciecamente il vecchio ciclo: se l'umidità ora è sopra la soglia minima, non irriga; se resta sotto soglia, acquisisce nuovamente le 3 letture secche e rispetta l'intervallo minimo prima di un nuovo ciclo.

**ERROR:** pompa OFF e stato latched (bloccato) fino al riavvio in simulazione. Non abbassare i limiti o automatizzare il reset per nascondere un errore. Un fault successivo non deve sovrascrivere arbitrariamente la prima causa utile. In futuro occorre una procedura di recupero controllato.

### 8.2 Isteresi e motivazione

Il 35% è la soglia di inizio, il 60% è l'obiettivo della sessione e il 100% non è un target. Ad esempio: 30% → dose → assorbimento → 42% → valutazione nuova dose → assorbimento → 61% → monitoraggio. L'acqua impiega tempo a raggiungere l'area della sonda e a distribuirsi nel terreno; l'erogazione continua fino al target rischierebbe sovra-irrigazione. Le soglie sono indipendenti dal volume massimo, non lo sostituiscono.

## 9. Budget idrico su finestra mobile

Un budget mobile considera la quantità nominale delle dosi iniziate nell'ultima finestra temporale rispetto al presente; non si azzera a mezzanotte. Evita, ad esempio, che una dose poco prima della mezzanotte e un'altra subito dopo aggirino il limite nelle 24 ore.

`WaterBudget` conserva un buffer circolare di timestamp `unsigned long` in RAM. La capacità è `MAX_WATER_ML / DOSE_ML` (divisione intera). `update()` rimuove le dosi per cui `millis() - timestamp >= WATER_BUDGET_WINDOW_MS`. `canWater()` richiede spazio per una dose intera; `recordDose()` conserva il momento di avvio autorizzato; `getWaitMs()` indica l'attesa fino alla scadenza della dose più vecchia, quando il budget è esaurito. Il calcolo è esatto per dosi nominali tutte della stessa dimensione nel corso di un'unica configurazione; le quantità reali sono stimate.

Esempio Ficus, budget 100 ml, dose 15 ml: 6 dosi virtuali → 90 ml utilizzati; 10 ml residui non bastano per una nuova dose da 15 ml. Il limite per ciclo di 3 dosi continua ad applicarsi anche se nel budget resta acqua (3 × 15 = 45 ml, quarto tentativo nello stesso ciclo → ERROR).

Esempio test con override budget 30 ml:

| Tempo simulato orientativo | Evento | Acqua conteggiata |
|---|---|---:|
| 0 s | Prima dose | 15 ml |
| 15 s | Seconda dose | 30 ml |
| 30 s | Terza dose richiesta, budget insufficiente | 30 ml, WAITING_LIMIT |
| 120 s dalla prima dose | Prima registrazione scade | 15 ml restanti nella finestra, nuova dose consentibile se il terreno lo richiede |
| 135 s dalla prima dose | Seconda registrazione originaria scade | Dipende dalle eventuali nuove dosi |

Le 2 min di simulazione non sono un programma di irrigazione. Nella modalità reale prevista la finestra vale 24 ore. Gli orari sono relativi al dispositivo acceso. Il budget, la fase e lo storico vengono persi al reset e non sono oggi persistenti. Non si può consentire irrigazione automatica reale al riavvio finché non è definita una politica affidabile: in alternativa alla persistenza, V1 supervisionata può richiedere riabilitazione esplicita solo dopo valutazione conservativa del budget precedente. In V2 o successivamente, prevedere storage affidabile e riferimento temporale valido, gestione crash/power loss e usura memoria; mai ricostruire timestamp assoluti da `millis()` dopo il reset.

## 10. Avvio, arresto e modalità operative

`StartupSafety` controlla l'autorizzazione a far procedere il motore. In simulazione accumula 3 misure valide e non abilita in presenza di errore; se `SIMULATION_AUTO_ARM=true`, si abilita automaticamente, altrimenti attende `A`. I 3 campioni iniziali di sicurezza sono distinti dai 3 campioni sotto soglia del motore; all'avvio già secco l'accensione del LED avviene dopo circa un secondo, non istantaneamente. Tempo indicativo, dipende dai tempi di inizializzazione e dal loop.

| Comando seriale | Esito |
|---|---|
| `A`/`a` | Abilita la simulazione se ci sono letture valide, calibrazioni confermate, nessun errore e nessuno stop latched; altrimenti `Abilitazione rifiutata` |
| `S`/`s` | Disabilita e blocca l'autorizzazione, chiama `pump.stop()`, mostra `Stop manuale` / `Riavvio richiesto`; nuova A non può sbloccare. |
| `?` | Stampa scheda, stato di abilitazione/errore, portata simulata |

Inviare un comando singolo per riga, con LF (`\n`) o CRLF (`\r\n`), non `None`. Il parser accetta solo un carattere non-spazio per riga e limita il lavoro a 16 caratteri per iterazione. `SIMULATION_AUTO_ARM` e `SIMULATION_MODE` sono distinti: il primo controlla l'autorizzazione automatica della simulazione; il secondo distingue il codice simulato dal percorso diagnostico non operativo reale. Impostando `SIMULATION_MODE = false`, **non si attiva la pompa reale**: Pump, Irrigation e StartupSafety la bloccano ancora; il sensore reale può essere letto RAW con la calibrazione non confermata.

Lo stop manuale congela la sessione operativa nell'implementazione attuale e il display sovrascrive lo stato della macchina a stati; non è previsto riprendere la stessa sessione con un nuovo ARM. La quota già riservata resta conteggiata. Un riavvio è consentito nei test simulati, non una soluzione per aggirare un blocco nel futuro prodotto reale. Il comando S è uno stop software, non un arresto fisico indipendente.

## 11. Interfaccia OLED e monitor seriale

### Vista animata (predefinita)

In `Config.h`, `ANIMATED_DISPLAY = true` seleziona la mascotte. Impostare `false` e ricompilare per la vista tecnica. [Anteprima su dati simulati](docs/Demetra-OLED.gif).

`AnimatedDisplay.h` gestisce le scene e `PlantCharacter.h` disegna la pixel art. Il periodo minimo tra fotogrammi è 80 ms, indipendente dal campionamento a 200 ms. L'avvio animato dura fino a 5,5 s (`SHOW_STARTUP_ANIMATION`), senza ritardare le dosi. Stop, errore e irrigazione lo interrompono. Per vederlo interamente avviare con il potenziometro sopra la soglia minima.

La percentuale segue la misura usata dal controllo, senza banda morta grafica. Le tacche indicano minimo e obiettivo. L'orologio mostra il tempo dall'ultima dose completata oppure il conto alla rovescia durante dose e attese. La goccia indica i ml conteggiati nella finestra mobile. Durante la dose compaiono numero di dose, limite e avanzamento. Il cuore con «Grazie!» segue la conferma dell'obiettivo dopo l'assorbimento.

### Vista tecnica

OLED 128×64, due fasce di colore fisiche (giallo/blu), dimensione caratteri 1. Layout della vista tecnica:

```text
DEMETRA - FICUS

Umidita: 48%
[########----------]
Monitoraggio
Ult:2m Acq:15ml
Min:35% Ob:60%
```

- Intestazione col profilo; umidità stabilizzata e barra grafica; `--` e barra vuota se misura invalida.
- Stato corrente di macchina a stati o sicurezza (errore con priorità).
- `Ult:` tempo trascorso dall'ultima dose normalmente completata, `--` se non disponibile. `Acq:` ml nominali nella finestra mobile, non acqua storica totale.
- Ultima riga contestuale: soglia minima/target, countdown fine dose, assorbimento, intervallo minimo, sblocco budget oppure diagnostica/errore. I tempi sono arrotondati in forma compatta s/m/h; messaggi lunghi possono essere troncati (seriale completo).
- Nella specifica iniziale era suggerito `Misura tra: ...`; l'interfaccia attuale mostra invece soglia/target in monitoraggio perché misura ogni 200 ms. Nessuna previsione certa della prossima irrigazione; eventuale stima in V4.
- `Acq` è virtuale in modalità simulazione. Non presentarla come misurazione di flusso reale.

Esempi dei log seriali correnti (formato illustrativo):

```text
ADC: 220 | Umidita: 30% | Sensore: OK | Stato: Irrigazione | Dosi: 1 | Acqua simulata: 15 ml | Budget residuo: 85 ml
ADC: 326 | Umidita: 45% | Sensore: OK | Stato: Attesa limite | Dosi: 2 | Acqua simulata: 30 ml | Budget residuo: 0 ml
ADC: 220 | Umidita: -- | Sensore: Guasto simulato | Stato: Errore | Dosi: 1 | Acqua simulata: 15 ml | Budget residuo: 85 ml | Errore: Guasto simulato
```

Il messaggio effettivo dipende da configurazione, letture e stato. Nel secondo esempio si assume override di 30 ml. La seriale è utile per diagnosi quando un testo non entra nei 21 caratteri circa dell'OLED.

## 12. Collaudi e criteri di regressione

Questi test sono la checklist di riproduzione per la V1 simulata; l'utente ha riferito esito positivo degli step e del collaudo finale, ma non abbiamo un report automatico con misure e timestamp per ogni caso. Re-eseguirli dopo modifiche importanti. Non testare una pompa fisica con il firmware simulato.

**Preparazione:** LED + potenziometro collegati, UNO R4 via USB, profilo Ficus, override `0, 0`, `SIMULATION_MODE=true`, `SIMULATION_AUTO_ARM=true`, `TEST_SENSOR_FAULT=false`. Compilare e caricare.

| ID | Test | Azione | Risultato atteso |
|---|---|---|---|
| T01 | Scheda e OLED | Scanner I²C o avvio Demetra | Indirizzo 0x3C, testo visibile, porta seriale funzionante |
| T02 | ADC e filtro | Ruotare 104 agli estremi e a metà | ADC circa 0/338/722, barra 0–100%, piccole oscillazioni attenuate |
| T03 | Avvio secco | Avviare con umidità 25%, auto-arm true | Dopo letture valide e secche consecutive, LED ON ~3 s |
| T04 | Soglia e target | 70% → 30%, durante assorbimento 45%, poi >60% | Dose, attesa, nuova dose se necessaria, poi monitoraggio |
| T05 | Dosi inefficaci | Con budget sufficiente mantenere umidità 30% | Dopo 2 dosi inefficaci, ERROR e LED OFF |
| T06 | Cap per ciclo | Partire sotto 35% e aumentare ≥2 punti per dose ma restare <60% | Dopo 3 dosi Ficus (45 ml), quarta richiesta rifiutata con `Limite dosi raggiunto` |
| T07 | Budget mobile | Override vaso 30 ml, 30%→40%→45% dopo le dosi, terza richiesta | `Attesa limite` prima del quarto tentativo/limite dosi; dopo 120 s dalla prima dose, se ancora <35%, ritorno a monitoraggio e possibile nuova irrigazione |
| T08 | Profili e portata | Cambiare Ficus/Pothos/Aloe; rispettare la soglia specifica | Dose LED rispettivamente 3/4/2 s, budget 15/20/10 ml nominali a dose |
| T09 | Timeout richiesta | Ficus override dose 30 ml, calibrazione 5 ml/s | Dose richiederebbe 6 s: rifiuto `Durata dose non valida`, LED OFF |
| T10 | Guasto sensore | A 25%, imposta `TEST_SENSOR_FAULT=true`, upload | LED se attivo si spegne alla prima rilevazione del fault (~2,5 s dall'inizializzazione, più tempo di scansione), ERROR bloccato |
| T11 | Autorizzazione manuale | `SIMULATION_AUTO_ARM=false`, riavvio al 25%; attendi e invia A/LF | `Attesa ARM`, LED OFF prima di A, poi irrigazione |
| T12 | Stop manuale | Durante dose inviare S/LF entro 3 s; poi A | LED OFF, `Stop manuale`, A rifiutata fino al riavvio |
| T13 | Diagnostica | Inviare `?`/LF | Nome scheda, stato, portata 5 ml/s simulata |
| T14 | Modalità non calibrata | Solo con attuatore fisico scollegato: modalità diagnostica `SIMULATION_MODE=false` | Lettura RAW visibile, umidità `--` con calibrazione non confermata, pompa OFF; comportamento da verificare ulteriormente |
| T15 | Build ESP32 | Installare core, scegliere FQBN corretto, compilare senza upload | Nessun errore, pin/ADC configurati correttamente, attivazione bloccata finché ADC non calibrato. Da eseguire |

Ripristinare tutte le modifiche temporanee dopo i test. Il test di budget richiede esplicitamente l'override a 30 ml: con 100 ml e tre dosi consecutive inefficaci/non sufficienti può intervenire invece il cap per ciclo. In caso di errore leggere la riga seriale completa prima di modificare i parametri. Non indebolire i controlli per ottenere un test verde.

## 13. Punti aperti e rischi da affrontare prima dell'attivazione reale

Questa sezione non descrive bug tutti già riprodotti; contiene limiti noti e possibili punti di revisione del codice ricostruito. Verificarli sul repository effettivo.

| Priorità | Punto | Intervento richiesto |
|---|---|---|
| Bloccante | Attuatore fisico ancora disabilitato | Conservare il gate in `Pump`, `Irrigation`, `StartupSafety`. Definire modalità esplicite di diagnostica, calibrazione supervisionata e reale; non attivare semplicemente cambiando `SIMULATION_MODE`. |
| Bloccante | Calibrazioni | Acquisire valori secco/umido, envelope plausibile, portata mL/s e tolleranze della scheda reale. Non riutilizzare ADC 722/760 o portata 5 ml/s per l'hardware fisico. |
| Bloccante | Reset / storico | Budget, tempi e stop sono in RAM; un reset li perde. Mantenere automatico reale disabilitato dopo reset finché non vengono ripristinati dati affidabili o eseguita una riabilitazione supervisionata conservativa. Persistenza prevista in V2. |
| Bloccante | Driver e alimentazione | Validare pinout, alimentazione separata, massa, pull-down, flyback, corrente/spunto, dissipazione, assenza di flusso per sifone e protezione da acqua. Verificare anche la limitazione di corrente delle uscite. |
| Alta | Timeout dipendente dal loop | Serial.print, trasferimenti I²C o blocco MCU possono ritardare il timeout. Verificare timeouts del bus, update dell'attuatore, frequenza di logging, watchdog/fail-safe appropriato; valutare protezione hardware indipendente. |
| Alta | Dose fisica vs nominale | La durata calcolata assume portata stabile. Gestire tolleranza, avvio/arresto, variabilità batteria, volume massimo reale e riserva conservativa. Non dichiarare erogazione misurata in continuo. |
| Alta | Telemetria durante stop/errori | L'aggiornamento budget è chiamato dall'irrigazione: se il controller sospende `irrigation.update()` in caso di stop o errore sensore, il contatore visualizzato può restare fermo. Riesaminare refresh di sola telemetria separato dalle decisioni, senza rimuovere latch di sicurezza. |
| Alta | Diagnosi di guasti | Range sulla media ADC non rileva tutti i guasti. Anche valori plausibili costanti possono derivare da guasto. Valutare test di coerenza, temporizzazione e ulteriori sensori senza affidarsi a false diagnosi. |
| Alta | Semantica delle sessioni e dei limiti | Oggi il raggiungimento del target chiude la sessione, il limite per ciclo porta a ERROR, mentre WAITING_LIMIT chiude/rivaluta il ciclo quando si libera budget. Documentare esattamente il comportamento, valutare con i test i casi di reset del contatore e non consentire nuovi cicli aggirando limiti complessivi. |
| Alta | Budget nominale e rollover | Verificare con test unitari la scadenza al limite, capienza non multipla della dose e rollover `millis()`. La struttura assume dose costante; per modifiche dinamiche in V2 serviranno volumi associati ai timestamp. Il tempo dall'ultima dose può ricominciare dopo rollover prolungato. |
| Media | Compatibilità ESP32 | Build con core reale, schema fisico GPIO/ADC e OLED a 3,3 V. `Hardware.h` riconosce UNO R4 WiFi ed ESP32 classico tramite macro; verificare macro/core installati. Non abilitare pompa attraverso driver non validato. |
| Media | OLED / seriale | Test senza OLED, bus bloccato, riavvio, monitor occupato e messaggi lunghi. Mostrare chiaramente SIM, diagnostica e reale quando saranno introdotte modalità multiple. Il nome di versione stampato è attualmente fisso `DEMETRA v1.0 - SIM`. |
| Media | Riproducibilità | Registrare versioni esatte dei core/librerie, FQBN, build e test. Verificare i file reali di VS Code e non committare file generati, segreti o configurazioni macchina inutili. |

## 14. Piano di integrazione reale (prossimo passo, non eseguire finché manca hardware)

### Fase R1 — Sensor-only

1. Conservare commit/tag della baseline simulata. Identificare i pin Hailege (VCC/GND/AO), non dedurre l'ordine dalle foto.
2. Scollegare alimentazione, rimuovere il potenziometro e collegare sensore a 3,3 V, GND e A0 secondo schema.
3. Mantenere pompa scollegata e non autorizzata; `SIMULATION_MODE=false` fornisce un percorso diagnostico RAW, non attiva la pompa. Verificare tensione AO con multimetro prima del collegamento ADC, range plausibile, rumore, direzione e letture non saturate.
4. Calibrare nel substrato scelto con profondità/posizione riproducibili, più letture e riferimento asciutto/umido dopo drenaggio; non disidratare pericolosamente il bonsai per cercare un estremo. Usare campioni separati o osservazioni supervisionate per validare le soglie. Non immergere l'elettronica della sonda.
5. Definire `REAL_CALIBRATION` con valori confermati, mantenendo l'attuatore disabilitato. Verificare stabilità, disturbi e risposta all'umidità. Registrare condizioni e misure (non soltanto il numero di ADC).

### Fase R2 — Driver e pump-only

1. A circuito disalimentato, montare IRLZ44N, Rg, Rpd, diodo e condensatori seguendo schema e datasheet. Tenere positivo batteria separato da scheda e GND comune. Controllare continuità, polarità, pinout, assenza di corti e tensione di gate a riposo.
2. Rimuovere LED simulato o mantenerlo su un'uscita indicatore separata. Non collegare pompa finché non sono verificati i segnali e le protezioni.
3. Definire una modalità di calibrazione manuale dedicata, esplicitamente supervisionata, con durata massima prudente, uscita LOW a boot e stop sempre disponibile. Non bypassare solo il blocco `!SIMULATION_MODE` o la verifica di calibrazione; progettare interlock e autorizzazione coerenti. La logica diagnostica attuale non permette di far funzionare la pompa fisica.
4. Con pompa immersa, alimentatore adatto/3×AA e tubo fissato in recipiente graduato, eseguire una breve prova controllata e misurare spunto/corrente, tensione sotto carico, temperatura e assenza di sifone. Fermarsi in caso di anomalie. La portata non è desumibile dalla corrente commerciale.
5. Misurare volume erogato e durata effettivi. Ripetere alla quota reale del tubo e con batteria nuova e parzialmente scarica. Verificare ripetibilità e margine di sicurezza; calibrare `REAL_PUMP_CALIBRATION`. Definire timeout e dose reali prudenti.

### Fase R3 — Integrazione e collaudo Ficus

1. Stabilire soglie e quantità iniziali conservative, motivate dalle misure sul vaso. Definire controllo del budget al riavvio e modalità reale supervisionata, senza riabilitazione automatica non verificata.
2. Verificare comportamento con sensore non valido, avvio/reset, timeout, mancato aumento umidità, limiti di dose, budget e arresto manuale. Testare OLED assente e condizioni di alimentazione anomale.
3. Eseguire prima una dose nel recipiente graduato, quindi una dose supervisionata sul substrato. Controllare distribuzione, drenaggio e variazione nel tempo; adattare parametri sulla base di misure, non di stime numeriche improvvisate.
4. Registrare eventi, letture prima e dopo, portata, quantità stimata e tempi di assorbimento su più cicli. Validare poi il profilo specifico del vaso. Prima dell'uso autonomo servono ulteriori protezioni e robustezza hardware/software.
5. Solo dopo esito positivo consolidare la release `v1.0.0` reale (o altra numerazione concordata). La migrazione ESP32 deve superare gli stessi test e le verifiche di livello elettrico.

### Modello di log di calibrazione (da compilare dopo le prove)

| Data/scheda | Sonda/substrato | Condizione | ADC grezzo | ADC filtrato | Note (posizione, temperatura, drenaggio) |
|---|---|---|---|---|---|
| | | | | | |

| Data/pompa | Alimentazione sotto carico | Altezza/tubo | Durata ms | Volume ml | Portata ml/s | Corrente/spunto, temperatura, note |
|---|---|---|---|---|---|---|
| | | | | | | |

## 15. Roadmap di prodotto

| Versione | Funzioni | Stato e criterio di completamento |
|---|---|---|
| `v1.0.0-sim` | UNO R4, OLED, pot/LED, moduli, profili, dosi, budget, diagnostica, seriale, start/stop | Milestone simulata completata secondo le conferme dell'utente; preservare baseline |
| V1 reale | Sonda, MOSFET, pompa, 3×AA dedicate all'attuatore, USB controller, calibrazioni e controllo avvio | In attesa hardware; collaudo supervisionato, sicurezza e parametri verificati |
| V2 | Configurazione locale con pulsanti, menu scelta/modifica profilo, persistenza, display timeout/sleep, animazioni informative, eventuale migrazione ESP32 | Dati coerenti dopo reboot e stessi test hardware/software; autonomia e alimentazione regolata da valutare |
| V3 | Pagina web locale tramite Wi-Fi su smartphone/PC: profilo, soglie, stato, storico, calibrazione guidata, credenziali/validazione | Funzioni locali affidabili, niente controllo remoto non protetto; adattatori rete WiFiS3 UNO e WiFi ESP32 |
| V4 | Storico, analisi velocità di asciugatura, effetto delle dosi, suggerimenti, adattamento entro limiti rigidi e previo consenso | Adattamento misurabile e controllato, non identificazione botanica automatica dalla sonda |

Evoluzioni hardware facoltative: serbatoio integrato, contenitore protetto, sensore livello acqua e feedback di flusso/corrente, alimentazione autonoma regolata e protezioni. L'autonomia richiede misure di consumo del controller, OLED, sensore, motore e batteria; le tre AA della V1 sono dedicate esclusivamente alla pompa.

## 16. Handoff operativo per Codex

Quando si riprende il lavoro con Codex:

1. Leggere questo README e tutti i sorgenti della cartella dello sketch. Esaminare `git status`, commit/tag e modifiche locali; non sovrascrivere modifiche utente o assumere che la conversazione coincida perfettamente con il repository.
2. Verificare la baseline `v1.0.0-sim` e ripetere i test pertinenti (build UNO R4 e regressioni; ESP32 separato). Annotare versioni core/librerie e differenze rispetto a questo README. Non inventare esiti di test non eseguiti.
3. **Prossima attività funzionale:** integrazione R1 sensor-only quando arriverà la sonda. Se non è ancora fisicamente disponibile, non inventare calibrazioni; limitarsi a revisione tecnica, test riproducibili, documentazione o preparazione controllata del software concordata con Diego.
4. Lavorare per piccoli passi verificabili. Conservare l'architettura modulare e tutte le funzionalità già implementate. Non riscrivere il progetto da zero, non passare a PlatformIO salvo richiesta, non aggiungere componenti/acquisti senza verifica del materiale esistente e necessità misurata.
5. Per modifiche operative, preparare patch direttamente sul repository (o file completi se richiesti), spiegare il motivo, i rischi, come testare e cosa è stato effettivamente verificato. Separare esplicitamente attività software da montaggio e misure fisiche. Chiedere conferma prima di abilitare hardware reale o cambiare i limiti di sicurezza.
6. Preservare i gate: modalità simulazione/diagnostica, ADC valido, calibrazione pompa valida, abilitazione startup, timeout, limite per ciclo, budget mobile, errore latched e stop. Non aggirare un gate per far partire la pompa. Prima dell'abilitazione reale concordare un disegno di commissioning e riavvio sicuro e collaudarlo.
7. Quando si lavora sul circuito usare colori e sigle espliciti, verificare breadboard/rail e aspettare riscontro a ogni fase critica. Prima di ogni cambio collegamenti disalimentare USB e pile. Non dichiarare test fisici completati senza riscontro dell'utente.
8. Aggiornare questo README e il log di calibrazione a decisione consolidata; mantenere una storia Git con commit piccoli, verificabili e messaggio chiaro. Separare funzionalità V1 dalle richieste V2+.

### Consolidamento Git suggerito

Se il repository è già Git, dopo aver esaminato lo stato ed escluso file generati o informazioni sensibili:

```bash
git status
# Aggiungere selettivamente i sorgenti e questo README
git add Demetra.ino Config.h Hardware.h PlantProfiles.h MoistureSensor.h Pump.h WaterBudget.h Irrigation.h StartupSafety.h Display.h DEMETRA_README.md
git commit -m "Complete Demetra V1 simulated firmware"
git tag -a v1.0.0-sim -m "Simulated firmware milestone"
```

Eseguire questi comandi una sola volta se appropriati e se il tag non esiste già. Il documento non attesta che il commit/tag siano stati creati. Se il README viene rinominato `README.md`, aggiornare il comando. Conservare il lavoro utente anche se ci sono differenze rispetto al codice in chat.

### Prompt di ripartenza suggerito

> Leggi DEMETRA_README.md e l'intero repository. Demetra è alla milestone v1.0.0-sim, verificata con UNO R4 WiFi, OLED, trimmer e LED. Non riscrivere le parti funzionanti. Confronta codice e documentazione, conserva le protezioni e individua eventuali discrepanze. Procedi con la prossima fase realmente eseguibile; se il sensore Hailege è disponibile, inizia dal collaudo sensor-only, lasciando l'irrigazione reale disabilitata. Per ogni modifica indica esito di compilazione/test e cosa resta da verificare fisicamente. Non usare dati di calibrazione inventati, non abilitare la pompa reale prima dei collaudi e chiedi conferma per collegamenti e attivazioni critiche. Aggiorna il README quando le decisioni sono consolidate.

## 17. Riferimenti tecnici e revisioni

Documenti di progetto originari: `Specifica_progetto_autoannaffiatore_v1.0.docx` (27 dicembre 2026) e `Inventario_componenti.txt` (v1.1, 26 dicembre 2026). I dettagli e le verifiche della simulazione derivano dalla conversazione di costruzione di Demetra. Riferimenti utili già richiamati durante il progetto (da consultare per verifiche specifiche):

- Arduino UNO R4 WiFi: <https://docs.arduino.cc/hardware/uno-r4-wifi/>; pinout <https://docs.arduino.cc/resources/pinouts/ABX00087-full-pinout.pdf>; datasheet <https://docs.arduino.cc/resources/datasheets/ABX00087-datasheet.pdf>.
- Core Renesas Arduino, definizione schede: <https://github.com/arduino/ArduinoCore-renesas/blob/main/boards.txt>.
- API ADC ESP32: <https://docs.espressif.com/projects/arduino-esp32/en/latest/api/adc.html>; I²C: <https://docs.espressif.com/projects/arduino-esp32/en/latest/api/i2c.html>.
- Arduino Maker Workshop: <https://github.com/thelastoutpostworkshop/arduino-maker-workshop>; monitor seriale: <https://learn.microsoft.com/en-us/cpp/embedded/serial-monitor>.
- Adafruit SSD1306: <https://github.com/adafruit/Adafruit_SSD1306>; GFX: <https://github.com/adafruit/Adafruit-GFX-Library>.
- Umidità e substrato: University of Tennessee, *Using Sensors in Nurseries, Garden Centers and Landscapes*, <https://utia.tennessee.edu/publications/wp-content/uploads/sites/269/2023/10/W800-A.pdf>; Illinois Extension, irrigazione piante da appartamento, <https://extension.illinois.edu/houseplants/watering>.
- Esigenze delle specie: Clemson Extension, Pothos, <https://hgic.clemson.edu/factsheet/how-to-grow-pothos-indoors-epipremnum-spp-care-cultivars-and-common-problems/>; Penn State Extension, Aloe, <https://extension.psu.edu/aloes-as-houseplants>. Queste indicazioni non forniscono la validazione delle soglie numeriche di Demetra.
- Per IRLZ44N, diodo, pompa e sensore effettivi, consultare datasheet del produttore e marcatura/lotto prima della prova; la specifica iniziale riporta i riferimenti di partenza.

| Revisione | Data | Contenuto |
|---|---|---|
| Specifica v1.0 | 27/12/2026 | Architettura e roadmap originali, prima della costruzione |
| `v1.0.0-sim` | 27/12/2026 | Simulazione UNO R4, OLED, potenziometro 104 calibrato, LED, firmware modulare, sicurezza e collaudo utente; questo README |

**Fine della baseline simulata. Prossimo passo: sensore reale Hailege, in modalità diagnostica e con attuatore disabilitato.**
