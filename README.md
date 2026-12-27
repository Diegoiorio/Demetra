# Demetra

Autoannaffiatore sperimentale con mascotte OLED, firmware Arduino e app Android nativa. **Solo simulazione con potenziometro e LED**. Il primo avvio usa Ficus bonsai. La modalità predefinita è Bluetooth LE.

![Catalogo delle piantine renderizzato su PC dalle illustrazioni di Sprout.java](docs/catalogo.png)

## Prima prova

1. Aprire `Demetra.ino` dalla cartella Demetra con Arduino UNO R4 WiFi. Configurazione provata in compilazione con core Renesas UNO 1.6.0, ArduinoBLE 2.1.1, Arduino_SpiNINA 0.0.2, Adafruit GFX 2.0.1, BusIO 1.17.4 e SSD1306 2.5.18.
2. Compilare con `arduino-cli compile --fqbn arduino:renesas_uno:unor4wifi .` e caricare sulla scheda. Sul monitor seriale a 115200 baud verificare l'avvio BLE. Il supporto ESP32 è sperimentale e non collaudato.
3. Installare l'app **0.3** su Android 8 o successivo. Aggiornare insieme firmware e app perché il protocollo DM2 sostituisce DM1. Autorizzare i dispositivi vicini, oppure la posizione fino ad Android 11. Selezionare la scheda trovata. Il menu **Connessione** permette di ripetere la ricerca, cambiare modalità, aprire le impostazioni del telefono o disconnettersi.
4. In Monitoraggio, toccare **Scegli** per attivare un profilo o il nome della pianta per aprirne la scheda. Il riquadro animato mostra la pianta attiva. **Personalizza** modifica un profilo a sei campi. Attendere la conferma prima di riavviare.
5. Confrontare nome e umidità con l'OLED, simulare un ciclo, poi verificare il ripristino dopo un riavvio. Il registro dell'acqua rimane in RAM e si azzera al riavvio. Il cambio di pianta conserva le dosi in corso di validità.

## Profili e limiti

Le 22 specie sono una selezione per casa e balcone in Italia. I numeri sono ipotesi per il simulatore, non soglie agronomiche validate. L'umidità è un indice relativo al sensore. Dose e limite richiedono misure sul vaso, sul substrato e sulla pompa. In particolare i substrati per orchidee richiedono una verifica dedicata.

La simulazione applica soglia, obiettivo, dose e limite su 120 secondi. I tempi di assorbimento e intervallo del profilo sono memorizzati ma sul banco valgono 10 e 15 secondi. Il profilo personalizzato accetta minimo 1–99%, obiettivo superiore fino al 100%, dose 5–25 ml, assorbimento 1–120 minuti, intervallo 1–48 ore e limite da una dose fino a 120 ml. Il firmware mantiene il massimo di tre dosi per ciclo.

`ProfileStore.h` conserva identificativo e configurazione personalizzata in EEPROM (byte 0–8 su UNO R4) o Preferences su ESP32. Controlla versione, intervalli e checksum al ripristino. Il formato non conserva puntatori. Gli identificativi di `PlantProfiles.h` e `android/Catalog.java` devono restare allineati.

## Collegamenti

- `DEMETRA_BLUETOOTH` in `Config.h` abilita la lettura GATT e la scrittura dell'indice (un byte) oppure dell'indice 3 seguito dai sei valori nell'ordine della scheda. Il prototipo BLE non autentica i client. Chi è vicino può cambiare e salvare il profilo simulato.
- `DEMETRA_WIFI` richiede un file locale `WifiLocal.h` con `constexpr char AP_KEY[] = "SOSTITUIRE_CON_PASSWORD";` e una password privata prima della compilazione. Collegare il telefono alla rete Demetra. UDP 192.168.4.1 porta 4210, richiesta `DM2?` o prefisso `DM2` seguito dagli stessi byte del BLE. Durante una dose il Wi-Fi è in pausa.
- `DEMETRA_NONE` esclude entrambe le connessioni. Il menu Android seleziona il trasporto sul telefono. Per cambiare radio sulla scheda occorre ricompilare.

## Compilazione e test

Su Windows, con JDK 17 e Android SDK 35, eseguire da PowerShell indicando percorsi assoluti.

```powershell
.\android\build.ps1 -Jdk C:\jdk17 -Tools C:\Android\build-tools\35.0.0 -Platform C:\Android\platforms\android-35
```

Lo script genera `android/Demetra.apk` con firma di prova locale. Conservare la stessa chiave per gli aggiornamenti. Non usare la chiave debug per distribuzioni pubbliche.

Per i test C++ da PC con memoria e tempo simulati eseguire `g++ -std=c++17 -Itests/host -I. tests/profiles.cpp -o profiles` e avviare il binario. Il test copre selezione, valori errati, memoria, budget, blocco durante il ciclo e formato della risposta. Restano da verificare su hardware la versione 0.3 e il salvataggio fisico, oltre alla resa Android sul telefono.

[Manuale tecnico e storico delle versioni precedenti](DEMETRA_README.md) · [Anteprima OLED](docs/Demetra-OLED.gif)
