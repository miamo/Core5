# Datenschutzerklärung / Privacy Policy – Core5

**Stand / Last updated:** 2026-12-11  
**App:** Core5 (`com.miamo.core5`)

---

## Deutsch

### 1. Grundsatz: 100 % lokale Datenspeicherung
Core5 ist eine Offline-First-Fitness-App. Alle von dir eingegebenen oder erzeugten Daten (Benutzerprofile, Trainingspläne, Workout-Sessions, Statistiken, Erfolge und Fortschrittsfotos) werden **ausschließlich lokal auf deinem Gerät** gespeichert.
- Keine Benutzerkonten, keine Cloud-Server des Entwicklers.
- Keine Werbung, keine Analyse-SDKs, kein Tracking, keine Weitergabe von Daten an Dritte.

### 2. Health Connect (optional, nur Schreibzugriff)
Wenn du die Funktion **Health Sync** in den Einstellungen aktivierst, bittet Core5 um folgende Health-Connect-Berechtigungen:
- `WRITE_EXERCISE` (Schreiben von abgeschlossenen Trainings-Sessions)
- `WRITE_TOTAL_CALORIES_BURNED` (Schreiben von geschätzten verbrannten Kalorien pro Session)

Core5 **liest keine** Gesundheitsdaten aus Health Connect aus und überträgt keine Gesundheitsdaten an externe Server. Die Verarbeitung von Daten, die aus Health Connect stammen oder dorthin geschrieben werden, folgt der [Google Health Connect Permissions Policy](https://support.google.com/googleplay/android-developer/answer/9888170) einschließlich der Anforderungen zur eingeschränkten Nutzung (*Limited Use*). Du kannst die Berechtigungen jederzeit in den Health-Connect-Einstellungen von Android widerrufen.

### 3. Weitere optionale Berechtigungen
- **Mikrofon (`RECORD_AUDIO`)**: Wird ausschließlich angefragt, wenn du Sprachbefehle aktivierst, und nur zur Steuerung von Workouts genutzt. Es werden keine Audioaufnahmen gespeichert oder an Server des Entwicklers gesendet.
- **Benachrichtigungen (`POST_NOTIFICATIONS`)**: Wird ausschließlich angefragt, wenn du tägliche Trainingserinnerungen aktivierst.
- **Kamera & Fotos**: Fortschrittsfotos werden über den Android-System-Fotoauswahldialog (*Photo Picker*) bzw. die System-Kamera-App aufgenommen und im App-eigenen Speicher abgelegt. Es wird kein genereller Zugriff auf deine Fotogalerie angefordert.
- **Backups**: Manuelle Exporte/Importe erfolgen ausschließlich auf deine Aktion hin über das Android Storage Access Framework (SAF).

### 4. Datenlöschung
Du kannst einzelne Fortschrittsfotos, Profile oder sämtliche App-Daten jederzeit direkt in den Einstellungen der App („Daten löschen“ / „Datenbank zurücksetzen“) oder durch Deinstallation der App vollständig entfernen.

### 5. Kontakt
Bei Fragen zum Datenschutz erreichst du den Entwickler unter: `[DEINE_EMAIL_EINTRAGEN]`

---

## English

### 1. Principle: 100% Local Data Storage
Core5 is an offline-first fitness application. All data you enter or generate (user profiles, workout plans, workout sessions, statistics, achievements, and progress photos) is stored **exclusively on your device**.
- No user accounts and no developer backend servers.
- No advertisements, no analytics SDKs, no tracking, and no third-party data sharing.

### 2. Health Connect (Optional, Write-Only)
If you enable **Health Sync** in Settings, Core5 requests the following Health Connect permissions:
- `WRITE_EXERCISE` (writing completed workout sessions)
- `WRITE_TOTAL_CALORIES_BURNED` (writing estimated calories burned per session)

Core5 **does not read** any health data from Health Connect and does not transmit health data to any external servers. The use of information related to Health Connect adheres to the [Health Connect Permissions Policy](https://support.google.com/googleplay/android-developer/answer/9888170), including the Limited Use requirements. You may revoke permissions at any time in your device's Health Connect settings.

### 3. Other Optional Permissions
- **Microphone (`RECORD_AUDIO`)**: Requested only when you enable Voice Commands, used solely for hands-free workout controls. No audio recordings are stored or uploaded to developer servers.
- **Notifications (`POST_NOTIFICATIONS`)**: Requested only when you enable daily Workout Reminders.
- **Camera & Photos**: Progress photos are added via the Android system Photo Picker or the system camera intent and saved privately in app storage. No broad media gallery permission is requested.
- **Backups**: Manual backup export/import runs solely on user action via the Android Storage Access Framework (SAF).

### 4. Data Deletion
You can delete individual progress photos, profiles, or all app data at any time directly inside Settings ("Clear Data" / "Reset Database") or by uninstalling the app.

### 5. Contact
For privacy inquiries, contact the developer at: `[INSERT_YOUR_EMAIL]`
