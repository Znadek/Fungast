# Fungast

App per segnare i propri posti nel bosco (funghi, castagne, frutti di bosco, asparagi…), ritrovarli con
bussola e mappa offline, registrare i percorsi e condividere i posti. Build, struttura e release sono nel
`README.md`.

## Decisioni di prodotto (non riproporre alternative)

- **Tutto in locale, niente backend.** Niente account, sync cloud o server: i dati stanno nel DB Room
  sul telefono. L'unica copia fuori è il backup automatico di Android/Google, scelto dall'utente.
- **Niente Bluetooth.** La condivisione avviene tramite QR (un posto alla volta) o file `.fungast`/GPX
  tramite il menu di condivisione.
- **Offline-first.** Mappe offline con MapLibre e tile OpenFreeMap (`liberty`). Non passare a
  tile.openstreetmap.org/OpenTopoMap: le loro regole vietano il download in blocco.
- **Niente Google Play Services**: posizione con `LocationManager` (fused/GPS/network), QR con ZXing.
  Unica eccezione decisa: la pubblicità.
- **Pubblicità con Google AdMob** (`Ads`, `AndroidAds`): banner adattivo in basso solo nella home
  e nei percorsi, mai in bussola, registrazione o modifica di un posto. Gli ID veri vanno in
  `composeApp/build.gradle.kts` (`admobRelease…`); la debug usa sempre gli ID di test. Annunci personalizzati con consenso: nello
  SEE/UK/Svizzera modulo di consenso UMP di Google prima di richiedere annunci, e "Opzioni privacy"
  in Impostazioni per cambiare la scelta. Non passare mai la posizione dell'utente ad AdMob.
  L'informativa (https://znadek.github.io/fungast/privacy.html) e i termini
  (https://znadek.github.io/fungast/terms.html) descrivono già questo comportamento: se cambia,
  vanno aggiornati (repo `Znadek/Znadek.github.io`, che ha già `app-ads.txt`).
- **Android prima, iOS dopo.** Le parti iOS (mappa, posizione, foto, percorsi, file) sono stub con
  `TODO`: servono un Mac e Xcode. Il codice iOS deve però compilare (vedi Comandi).

## Lingua e stile

- L'utente scrive in italiano: rispondi in italiano.
- Codice, commenti e messaggi di commit in inglese.
- Testi dell'interfaccia nelle risorse, mai scritti nel codice: `commonMain/composeResources/values*/strings.xml`
  (`stringResource(Res.string.…)`). Lingue: italiano (`values-it`), inglese (`values`, usato anche per
  le lingue non supportate), tedesco, francese, spagnolo, portoghese (brasiliano), polacco. Ogni testo
  nuovo va aggiunto in tutte e 7. I testi della notifica dei percorsi e dello scanner QR sono nelle
  risorse Android (`androidMain/res/values*/strings.xml`). Lingua e tema (chiaro/scuro) si scelgono dal menu ⋮ → "Impostazioni"
  (`AppLanguage`; da Android 13 è anche nelle impostazioni di sistema dell'app).
- I nomi italiani di `SpotCategory`/`SpotQuantity` (`fileLabel`) sono quelli scritti nei GPX: non tradurli.
- Rispetta lo stile del codice esistente: commenti brevi che spiegano il *perché*, nomi espliciti.

## Architettura

- Kotlin Multiplatform + Compose Multiplatform. Logica, UI e dati in `commonMain`; in
  `androidMain`/`iosMain` solo ciò che dipende dalla piattaforma, dietro interfacce in `commonMain`
  (`LocationProvider`, `PhotoPicker`, `RouteRecorder`, `FileExchange`, `QrScanner`, …).
- **Servizi legati all'Activity** (permessi, fotocamera, file picker, avvio del servizio dei percorsi)
  registrano i loro launcher alla creazione di `MainActivity` e vengono chiamati dalla UI, non dai
  ViewModel (che vivono più a lungo dell'Activity). I ViewModel lavorano solo su DB e `PhotoStore`.
- Navigazione semplice: enum `Screen` in `App.kt`, nessuna libreria.
- Il DB è la fonte di verità anche per la registrazione dei percorsi: la route "aperta" (`endedAt == null`)
  è quella in registrazione. `RouteRecordingService` (servizio foreground di tipo location) si limita a
  passare le posizioni a `RouteTracker`.
- Foto: file JPEG in `filesDir/photos` (max 1600 px), nel DB ci sono solo i nomi dei file.
- Formato `.fungast`: JSON versionato, separato dalle entity Room (DTO in `FungastFile.kt`). Solo
  aggiunte compatibili: le versioni vecchie dell'app devono continuare a leggere i file nuovi
  (`ignoreUnknownKeys`; per esempio `category` viene ancora scritto accanto a `categories`).

## Database (Room)

- Ogni modifica allo schema richiede: incremento di `version`, una `AutoMigration` (con spec se si
  rinomina o elimina qualcosa) e il JSON dello schema generato in `composeApp/schemas/` da committare.
- Mai migrazioni distruttive: l'utente ha dati veri sul telefono.
- Gli aggiornamenti concorrenti (servizio + UI) usano query `UPDATE` su singola colonna, non `@Update`
  dell'intera riga.

## Comandi

```
./gradlew :composeApp:testDebugUnitTest          # test (commonTest, eseguiti su JVM)
./gradlew :composeApp:assembleDebug              # build Android
./gradlew :composeApp:compileKotlinIosArm64      # verifica che il codice iOS compili (anche su Linux)
./gradlew :composeApp:installDebug               # installa sul telefono collegato via adb
```

- Telefono di test: Motorola moto g55 via USB (`adb devices`). Sopra c'è la build **debug**.
- Installa sempre sopra la versione esistente (`installDebug`). **Non disinstallare mai l'app**: si
  cancellano i dati veri dell'utente (posti, foto, percorsi).
- Per il debug sul telefono: `adb logcat`, `adb shell run-as com.fungast.app ls files databases`.

## Modo di lavorare

- Ogni funzione nuova va provata dall'utente sul telefono **prima** del commit: build, test, iOS compile,
  installazione, poi aspetta il suo "funziona, fai il commit".
- Commit sul branch `kmp-room-spots` e push. Nessuna PR verso `main` finché l'utente non la chiede.
- Le scelte di prodotto ambigue (cosa entra in un export, dove mostrare una funzione…) vanno chieste
  all'utente, con un'opzione consigliata.
- Quando aggiungi o cambi una funzione visibile all'utente, aggiorna anche la guida
  (`ui/guide/GuideScreen.kt`).

## Lavori aperti

- I percorsi non sono ancora nell'export `.fungast` né nel GPX.
- Prima della release con la pubblicità: l'utente crea in AdMob l'app, l'unità banner e il messaggio
  GDPR e dà gli ID (vanno in `admobRelease…` in `composeApp/build.gradle.kts`); poi versione 4 / "1.2".
  In Play Console: URL dell'informativa, "Contiene annunci", Sicurezza dei dati (ID pubblicità
  raccolto da AdMob) e dichiarazione dell'ID pubblicità.
- Play Console, dichiarazione dei servizi in primo piano (tipo "Location"), da finire: l'utente deve
  registrare il video (registratore schermo Motorola, intero schermo, senza audio, con i tocchi; non
  bloccare lo schermo, andare alla home) e caricarlo su YouTube "Non in elenco". Nel video: avvio di
  "Registra percorso", notifica nella tendina, home o un'altra app mentre si cammina, ritorno con la
  distanza aumentata, "Interrompi" e salvataggio. Usare un posto di prova, non quelli veri. Alla
  domanda sulla posizione in background rispondere di no: l'app non ha `ACCESS_BACKGROUND_LOCATION`.
  Testo per il modulo: "Fungast lets users record the route they walk in the woods, so they can see
  it on the map and find their way back (e.g. to their car). Recording is started only by the user
  with the "Record route" button and keeps running with the screen off through a location
  foreground service, with an ongoing notification for its whole duration. The user stops it at any
  time from the app. Positions are saved only on the device and never sent to the developer or to
  third parties."
- Scheda dello store in `fastlane/metadata/android/<lingua>/` (titolo ≤ 30, breve ≤ 80, completa ≤ 4000
  caratteri), in tutte e 7 le lingue: se cambiano le funzioni, aggiornala. Icona e immagine in
  evidenza in `images/`; gli screenshot attuali li ha fatti l'utente.
- Da provare: screenshot dello store con un'app demo separata (`applicationIdSuffix ".demo"`, senza
  pubblicità, modifica alla build temporanea e non committata), con posti di esempio inventati
  importati da un file `.fungast`, la barra di stato pulita con la modalità demo di Android e gli
  screenshot presi via `adb`. Alla fine si disinstalla solo l'app demo: i dati veri dell'utente non
  si toccano.
- Gli stub iOS da implementare su macOS.
- Backup automatico: limite di 25 MB per app. Le mappe offline sono escluse, le foto incluse (scelta
  dell'utente); con molte foto il backup si ferma.
