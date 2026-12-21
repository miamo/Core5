# Core5 – Google Play Console Upload-Checkliste & Formular-Spickzettel

## 0. Vor dem Start (2 Minuten)
1. **Support-E-Mail:** Bereits eingetragen (`miamo74@hotmail.de`) in `PRIVACY_POLICY.md` und `docs/index.html` – dieselbe E-Mail auch in der Play Console unter *Store-Einstellungen → Kontaktdaten* eintragen.
2. **GitHub Pages aktivieren** (einmalig auf GitHub unter `github.com/miamo/Core5` → **Settings → Pages**):
   - Source: **Deploy from a branch**
   - Branch: **`master`**, Ordner: **`/docs`** → **Save**
   - Danach ist deine Datenschutzerklärung live unter:
     `https://miamo.github.io/Core5/`
3. **Keystore extern sichern:**
   - Kopiere `C:\Users\miamo\Core5_keystore_backup\` (`core5-upload-key.jks` + `keystore.properties`) in deinen Passwortmanager / auf einen USB-Stick.

---

## 1. App in Google Play Console erstellen
- **App-Name:** `Core5 – Bodyweight Fitness`
- **Paketname (aus AAB):** `com.miamo.core5`
- **Standardsprache:** Deutsch (Deutschland) `de-DE`
- **App oder Spiel:** App
- **Kostenlos oder kostenpflichtig:** **Kostenpflichtig** *(wichtig: eine einmal als kostenlos veröffentlichte App kann später bei Google Play nicht mehr in kostenpflichtig geändert werden!)*
- **Kategorie:** Gesundheit & Fitness (`Health & Fitness`)
- **Tags (Empfehlung):** Fitness, Workout, Heimtraining, Eigengewicht, Tracker
- **Preis:** **1,99 €** (oder **2,00 €**) unter *Monetarisierung → App-Preise*

---

## 2. App-Inhalte (Pflichtformulare)

### Datenschutzerklärung
- **URL:** `https://miamo.github.io/Core5/`

### Werbung
- Enthält deine App Werbung? → **Nein, meine App enthält keine Werbung.**

### App-Zugriff
- Ist die gesamte App ohne besondere Zugangsdaten nutzbar? → **Alle Funktionen sind ohne besonderen Zugriff verfügbar.** *(Kein Login nötig!)*

### Altersfreigabe (IARC)
- Kategorie: **Dienstprogramm, Produktivität, Kommunikation oder Sonstiges** (bzw. Gesundheit/Fitness)
- Gewalt, sexuelle Inhalte, Sprache, Glücksspiel, Nutzerinteraktion, Standortweitergabe, digitale Käufe → **Alles „Nein“**
- Erwartetes Ergebnis: **USK 0 / PEGI 3 / Everyone**

### Zielgruppe & Inhalte
- Zielgruppe: **18 Jahre und älter** *(oder 13+ – bei 18+ bzw. 16+ vermeidest du zusätzliche Familienrichtlinien-Prüfungen)*
- Spricht die App unbeabsichtigt Kinder an? → **Nein**

### Datensicherheit (Data Safety)
- **Erhebt oder teilt deine App die erforderlichen Nutzerdatentypen?** → **Nein**
  - *Begründung laut Google-Play-Definition:* „Datenerhebung“ bedeutet Übertragung vom Gerät weg. Core5 speichert Profile, Workouts, Statistiken und Fortschrittsfotos **ausschließlich lokal** auf dem Gerät. Auch Health Connect schreibt nur lokal in die Android-Health-Connect-App auf demselben Gerät.
- **Hinweis:** Falls Google im Review nach `RECORD_AUDIO` fragt: Mikrofon wird nur optional auf Nutzeraktion für lokale Sprachbefehle verwendet; keine Audio-Speicherung, keine Übertragung.

### Gesundheits-Apps (Health Apps Declaration – Pflicht wegen Health Connect!)
- **Welche Gesundheitsfunktionen bietet deine App?**
  - ✅ **Aktivität und Fitness** *(Activity and fitness)*
- **Health Connect Berechtigungen (exakt aus `AndroidManifest.xml`):**
  - `android.permission.health.WRITE_EXERCISE`
  - `android.permission.health.WRITE_TOTAL_CALORIES_BURNED`
- **Begründung (DE / EN zum Einkopieren):**
  - **EN (empfohlen für das Google-Review-Team):**
    > Core5 is an offline bodyweight workout tracker (pull-ups, squats, push-ups, dead bug, plank). When the user explicitly enables "Health Sync" in Settings, Core5 writes completed workout sessions (`WRITE_EXERCISE`) and estimated calories burned (`WRITE_TOTAL_CALORIES_BURNED`) to Health Connect so users can see their Core5 bodyweight workouts alongside their other fitness data in Health Connect. Core5 does not read any data from Health Connect and does not send any health data to external servers.
- **Hinweis zum Health-Connect-Review:** Google prüft das Vorhandensein der Rationale-Seite (`HealthConnectRationaleActivity`) sowie die Erwähnung von Health Connect & Limited Use in der Datenschutzerklärung – **beides ist in Core5 bereits eingebaut!**

---

## 3. Store-Eintrag & Grafiken hochladen
- **Texte (DE + EN):** aus `play-store/PLAY_STORE_LISTING.md` kopieren *(Englisch über „Übersetzungen verwalten → Englisch (USA)“ hinzufügen)*
- **App-Symbol (512 × 512 PNG):** `play-store/graphics/icon_512x512.png`
- **Funktionsgrafik / Feature Graphic (1024 × 500 PNG):** `play-store/graphics/feature_graphic_1024x500.png`
- **Smartphone-Screenshots:** alle PNGs aus `play-store/screenshots/` (mindestens 2, ideal 4–8 Stück)

---

## 4. Release erstellen & AAB hochladen
1. Gehe zu **Testen → Geschlossener Test** *(bei neuen persönlichen Entwicklerkonten seit Nov. 2023 verlangt Google vor dem Produktions-Release 14 Tage geschlossenen Test mit mindestens 12 angemeldeten Testern)*.
2. **Track verwalten → Neuen Release erstellen**.
3. **Google Play App-Signatur:** Standard („Google verwaltet und schützt deinen App-Signaturschlüssel“) aktivieren – dein `core5-upload-key.jks` dient dann als Upload-Schlüssel.
4. Datei hochladen:
   `app/build/outputs/bundle/release/app-release.aab` *(Version `1.5.0`, `versionCode 2`, 36,50 MB)*
5. Release-Hinweise (DE & EN) aus `play-store/PLAY_STORE_LISTING.md` einfügen → **Weiter → Speichern → Zur Überprüfung senden**.

---

## 5. Für spätere Updates
- In `app/build.gradle.kts` `versionCode` erhöhen (z. B. `2 → 3`) und `versionName` anpassen (z. B. `"1.5.1"`).
- `./gradlew :app:bundleRelease` ausführen → neues signiertes `app-release.aab` hochladen.
