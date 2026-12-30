# TrudelSleep

Eine minimalistische, augenschonende Android-App zum Tracken von Babyschlaf – entwickelt mit Kotlin, Jetpack Compose (Material 3), Room und Jetpack Glance.

## Funktionen

- **Mehrere Kinder verwalten:** Schneller Wechsel in der App sowie eigene Home-Screen-Widgets pro Kind.
- **Ein-Tipp-Aufzeichnung:** Großer *„Jetzt eingeschlafen“* / *„Jetzt aufgewacht“*-Knopf sowie manuelle Erfassung und Bearbeitung über Datums- und Uhrzeitauswahl.
- **Schnelle Zeit-Anpassung:** `-15 Min`, `-5 Min` und `+5 Min` Knöpfe verschieben den zuletzt gesetzten Zeitstempel (Einschlafzeit beim Schlafen, letzte Aufwachzeit im Wachzustand) – mehrfach tippbar.
- **Skalierbares Home-Screen-Widget:** Zeigt ausschließlich den Namen des gewählten Kindes und den Schlafen/Wach-Umschalter; passt sich flexibel an kompakte (`2×2`) und breite (`4×1`) Widget-Größen an.
- **7-Tage-Übersicht:** Visuelle 24-Stunden-Zeitleiste (Tag- vs. Nachtschlaf) mit Tages- und Durchschnittswerten sowie bearbeitbaren Einzeleinträgen. Ältere Einträge bleiben dauerhaft in der lokalen Datenbank erhalten.
- **Schlaf-Schätzung (Prognose):** Wachfenster-basierte Schätzung mit Tag/Nacht-Trennung auf Basis der letzten 7 Tage (inkl. Hinweis, solange noch zu wenige Daten vorliegen).
- **Erinnerungen:** Optional aktivierbare Benachrichtigung vor dem geschätzten nächsten Schläfchen (Standard: `30 Min` Vorlaufzeit), mit separatem Schalter zum Deaktivieren der abendlichen Bettgehzeit-Erinnerung.
- **CSV-Export & -Import:** Alle Kinder gemeinsam als UTF-8-CSV exportierbar und ohne Duplikate wieder importierbar (Merge).
- **Nachtmodus:** Material-3-Design mit gedämpftem Nachtmodus, Hellmodus oder automatischer System-Anpassung.

## APK installieren

Die direkt installierbare Android-APK liegt im Repository unter:

- [`apk/TrudelSleep.apk`](apk/TrudelSleep.apk)

Zur Installation auf einem Android-Gerät (Android 8.0 / API 26 oder neuer) die APK herunterladen, öffnen und ggf. die Installation aus dieser Quelle einmalig erlauben.

## Selbst bauen

Voraussetzungen: JDK 17+, Android SDK (API 35).

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

## Projektstruktur

- `app/src/main/java/de/trudelsleep/app/data/` – Room-Datenbank, DataStore-Einstellungen, Repository
- `app/src/main/java/de/trudelsleep/app/domain/` – Schlaf-Prognose (`SleepPredictor`), CSV-Codec (`SleepCsvCodec`), 7-Tage-Timeline
- `app/src/main/java/de/trudelsleep/app/notifications/` – Erinnerungs-Scheduler (`ReminderScheduler`), BroadcastReceiver & Boot-Wiederherstellung
- `app/src/main/java/de/trudelsleep/app/widget/` – Skalierbares Jetpack-Glance-Widget & Konfigurationsdialog
- `app/src/main/java/de/trudelsleep/app/ui/` – Material-3-Compose-Oberfläche (Heute, 7 Tage, Optionen)
