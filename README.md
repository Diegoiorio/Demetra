# Demetra

Autoannaffiatore sperimentale con mascotte OLED, firmware Arduino e app Android nativa. **Solo simulazione con potenziometro e LED**. Il primo avvio usa Ficus bonsai. La modalità predefinita è Bluetooth LE.

![Catalogo delle piantine renderizzato su PC dalle illustrazioni di Sprout.java](docs/catalogo.png)

## Prima prova

1. Aprire `Demetra.ino` dalla cartella Demetra con Arduino UNO R4 WiFi. Configurazione provata in compilazione con core Renesas UNO 1.6.0, ArduinoBLE 2.1.1, Arduino_SpiNINA 0.0.2, Adafruit GFX 2.0.1, BusIO 1.17.4 e SSD1306 2.5.18.
2. Compilare con `arduino-cli compile --fqbn arduino:renesas_uno:unor4wifi .` e caricare sulla scheda. Sul monitor seriale a 115200 baud verificare l'avvio BLE. Il supporto ESP32 è sperimentale e non collaudato.
3. Installare l'app **0.4.3** su Android 8 o successivo. Aggiornare insieme firmware e app perché il protocollo DM3 sostituisce DM2. Autorizzare i dispositivi vicini, oppure la posizione fino ad Android 11. Selezionare la scheda trovata. Il menu **Connessione** permette di ripetere la ricerca, cambiare modalità, aprire le impostazioni del telefono o disconnettersi.
4. In Monitoraggio, toccare **Scegli** per attivare un profilo o il nome della pianta per aprirne la scheda. Il riquadro animato mostra la pianta attiva. **Personalizza** modifica un profilo a sei campi. Attendere la conferma prima di riavviare.
5. Confrontare nome e umidità con l'OLED, simulare un ciclo, poi verificare il ripristino dopo un riavvio. Il registro dell'acqua rimane in RAM e si azzera al riavvio. Il cambio di pianta conserva le dosi in corso di validità.

## Catalogo e aggiornamento dalla 0.3

Il catalogo completo vive in `android/Catalog.java`. Il telefono filtra per parole, nome comune, scientifico e sinonimi, con o senza accenti. Categoria, fabbisogno e ambiente si combinano. **Azzera** ripristina la vista completa. La stella aggiunge ai preferiti e **Recenti** conserva le ultime otto scelte confermate.

**Personalizza → Salva** archivia sul telefono nome, sagoma e valori anche senza connessione. **Salva e scegli** invia inoltre la configurazione alla scheda. **Le mie** permette di riaprire, modificare e rimuovere i profili locali (fino a 100). Un salvataggio solo locale non cambia il profilo sulla scheda. Installare l'APK come aggiornamento con la stessa firma. Disinstallare l'app o cancellarne i dati elimina l'archivio locale.

La scheda conserva solo il profilo attivo, con nome breve fino a sei caratteri e sagoma. Per i profili personali il codice deriva dal nome, con suffisso in caso di collisione. Il nome completo è locale. In assenza di dati validi, il profilo di partenza è Ficus bonsai.

Al primo collegamento dopo la 0.3, l'app recupera l'ultimo set personalizzato dalla scheda se presente. Se l'OLED indica **Importa da app**, toccare il riquadro della pianta nell'app e confermare con **Scegli**. Per quelle piante la 0.3 memorizzava soltanto l'indice. L'irrigazione simulata resta in pausa fino alla conferma. Ficus e il profilo personalizzato sono già interpretabili senza telefono.

![Otto sagome OLED per casa, bonsai, succulente, aromatiche, fiori, orto, frutta e tropicali](docs/oled-categorie.png)

## Profili e limiti

Le 80 piante sono una selezione per casa e balcone in Italia. I numeri sono ipotesi per il simulatore, non soglie agronomiche validate. L'umidità è un indice relativo al sensore. Dose e limite richiedono misure sul vaso, sul substrato e sulla pompa. In particolare i substrati per orchidee richiedono una verifica dedicata.

La simulazione applica soglia, obiettivo, dose e limite su 120 secondi. I tempi di assorbimento e intervallo del profilo sono memorizzati ma sul banco valgono 10 e 15 secondi. Il profilo personalizzato accetta minimo 1–99%, obiettivo superiore fino al 100%, dose 5–25 ml, assorbimento 1–120 minuti, intervallo 1–48 ore e limite da una dose fino a 120 ml. Il firmware mantiene il massimo di tre dosi per ciclo.

Le schede riportano fasce di temperatura indicative di crescita, non temperature minime di sopravvivenza. Approfondimenti generali sulla coltivazione nelle guide RHS per [piante da interno](https://www.rhs.org.uk/plants/types/houseplants/easy-care), [aromatiche](https://www.rhs.org.uk/herbs/growing), [succulente](https://www.rhs.org.uk/plants/types/cacti-succulents/houseplants/growing-guide) e [ortaggi in contenitore](https://www.rhs.org.uk/vegetables/containers), e nelle [schede di Bonsai Empire](https://www.bonsaiempire.com/tree-species/). Le dosi del simulatore sono scelte di progetto.

`ProfileStore.h` salva il profilo in EEPROM (byte 0–15 su UNO R4) o Preferences su ESP32. Controlla versione, intervalli e checksum al ripristino. Il messaggio DM3 di 14 byte contiene il nome OLED ASCII maiuscolo o numerico (7 byte con terminatore e padding a zero), la categoria (0–7) e i sei valori nell'ordine della scheda. Il firmware non contiene gli indici del catalogo corrente.

## Correzione BLE 0.4.3

Aggiornare firmware e APK insieme. Lo stato BLE è un pacchetto binario D4 di 21 byte, leggibile con una singola risposta ATT già con MTU 23. Il valore viene inizializzato prima che la scheda sia visibile. Questo evita la lettura a segmenti che poteva terminare con GATT 7 (offset non valido). Nessuna modifica alla memoria dei profili, al comando di selezione o al Wi-Fi. L’app accetta ancora il testo DM3 dai vecchi firmware, ma la correzione della lunghezza richiede il nuovo firmware.

Per il collaudo tenere aperta l’app, verificare la prima lettura, poi cambiare il potenziometro e selezionare un profilo. Spegnere e riaccendere la scheda e controllare il recupero dei valori. La prova su telefono e scheda resta necessaria.

## Collegamenti

- `DEMETRA_BLUETOOTH` in `Config.h` abilita la lettura GATT e la scrittura del profilo DM3 completo. Il prototipo BLE non autentica i client. Chi è vicino può cambiare e salvare il profilo simulato.
- `DEMETRA_WIFI` richiede un file locale `WifiLocal.h` con `constexpr char AP_KEY[] = "SOSTITUIRE_CON_PASSWORD";` e una password privata prima della compilazione. Collegare il telefono alla rete Demetra. UDP 192.168.4.1 porta 4210, richiesta `DM3?` o prefisso `DM3` seguito dagli stessi byte del BLE. Durante una dose il Wi-Fi è in pausa.
- `DEMETRA_NONE` esclude entrambe le connessioni. Il menu Android seleziona il trasporto sul telefono. Per cambiare radio sulla scheda occorre ricompilare.

## Compilazione e test

Su Windows, con JDK 17 e Android SDK 35, eseguire da PowerShell indicando percorsi assoluti.

```powershell
.\android\build.ps1 -Jdk C:\jdk17 -Tools C:\Android\build-tools\35.0.0 -Platform C:\Android\platforms\android-35
```

Lo script genera `android/Demetra.apk` con firma di prova locale. Conservare la stessa chiave per gli aggiornamenti. Non usare la chiave debug per distribuzioni pubbliche.

Per i test C++ da PC con memoria e tempo simulati eseguire `g++ -std=c++17 -Itests/host -I. tests/profiles.cpp -o profiles` e avviare il binario. Il test copre selezione, valori errati, memoria, budget, blocco durante il ciclo e formato della risposta. Restano da verificare su hardware la versione 0.4 e il salvataggio fisico, oltre alla resa Android sul telefono.

[Manuale tecnico e storico delle versioni precedenti](DEMETRA_README.md) · [Anteprima OLED](docs/Demetra-OLED.gif)

Per provare anche il trasferimento dei dati Java → C++ su Windows con JDK 17 e g++, dalla radice del progetto:

```powershell
javac -encoding UTF-8 -d $env:TEMP android/Catalog.java android/BleState.java tests/CatalogTest.java tests/BleStateTest.java
java -ea -cp $env:TEMP it.diego.demetra.CatalogTest "$env:TEMP/demetra-frames.bin"
g++ -std=c++17 -Itests/host -I. tests/profiles.cpp -o profiles.exe
.\profiles.exe "$env:TEMP/demetra-frames.bin" "$env:TEMP/demetra-replies.bin"
java -ea -cp $env:TEMP it.diego.demetra.BleStateTest "$env:TEMP/demetra-replies.bin"
```
