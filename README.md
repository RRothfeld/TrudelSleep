# TrudelSleep

**Minimalistischer, augenschonender Babyschlaf-Tracker für Android – kostenlos, werbefrei, 100 % offline & Open Source (FOSS).**

[![Lizenz: MIT](https://img.shields.io/badge/Lizenz-MIT%20(FOSS)-46509A.svg)](LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84.svg)](#installation)
[![Keine Werbung](https://img.shields.io/badge/Werbung%20%26%20Tracking-Keine-2E7D32.svg)](#datenschutz--foss)
[![Aktuelle Version](https://img.shields.io/badge/Release-v1.0.2-D98A36.svg)](https://github.com/RRothfeld/TrudelSleep/releases/latest)

---

> ### Aktuelle Android-APK herunterladen
>
> **[TrudelSleep-v1.0.2.apk direkt herunterladen (GitHub Release)](https://github.com/RRothfeld/TrudelSleep/releases/latest/download/TrudelSleep-v1.0.2.apk)**
>
> Alle Releases: **[GitHub Releases](https://github.com/RRothfeld/TrudelSleep/releases/latest)** · Direkt im Repository: [`apk/TrudelSleep-v1.0.2.apk`](apk/TrudelSleep-v1.0.2.apk)

---

## Datenschutz & FOSS

- **100 % kostenlos & Open Source:** Unter der [MIT-Lizenz](LICENSE) veröffentlicht – der komplette Quellcode ist offen einsehbar.
- **Keine Werbung, keine Abos, keine In-App-Käufe.**
- **Kein Tracking & kein Account:** Keine Analyse-SDKs, keine Cloud-Pflicht, keine Anmeldung.
- **100 % Offline:** TrudelSleep fordert im [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) **keine Internet-Berechtigung** an. Alle Daten bleiben ausschließlich lokal auf deinem Gerät und lassen sich jederzeit als offene CSV-Datei sichern.

## Beispiel-Screenshots

| Heute & Schätzung | 7-Tage-Übersicht | Home-Screen-Widgets (`1×1`–`4×1`) | Optionen & CSV |
| :---: | :---: | :---: | :---: |
| ![Heute Ansicht](docs/screenshots/01_heute.png) | ![7-Tage-Übersicht](docs/screenshots/02_sieben_tage.png) | ![Home-Screen-Widgets](docs/screenshots/03_widgets.png) | ![Optionen und CSV](docs/screenshots/04_optionen.png) |

## Funktionen

- **Mehrere Kinder verwalten:** Schneller Wechsel in der App sowie eigene Home-Screen-Widgets pro Kind.
- **Ein-Tipp-Aufzeichnung:** Großer *„Jetzt eingeschlafen“* / *„Jetzt aufgewacht“*-Knopf mit Live-Timer sowie manuelle Erfassung und Bearbeitung über Datums- und Uhrzeitauswahl.
- **Schnelle Zeit-Anpassung:** `-15 Min`, `-5 Min` und `+5 Min` Knöpfe verschieben den zuletzt gesetzten Zeitstempel (Einschlafzeit beim Schlafen, letzte Aufwachzeit im Wachzustand) – einfach mehrfach tippbar.
- **Skalierbares Home-Screen-Widget:** Zeigt nur den Namen des gewählten Kindes und den Schlafen/Wach-Umschalter; passt sich flexibel von **`1×1`** über `2×2` bis `4×1` sowie an den Hell-/Dunkelmodus des Systems an.
- **7-Tage-Übersicht:** Visuelle 24-Stunden-Zeitleiste (Tag- vs. Nachtschlaf, sauber über Mitternacht getrennt) mit Durchschnittswerten und bearbeitbaren Einzeleinträgen. Ältere Einträge bleiben dauerhaft lokal gespeichert.
- **Schlaf-Schätzung (Prognose):** Wachfenster-basierter 7-Tage-Durchschnitt mit automatischer Tag-/Nacht-Trennung und Tageszeit-Buckets (inkl. Hinweis bei noch zu geringer Datenbasis).
- **Erinnerungen:** Optional aktivierbare Benachrichtigung vor dem geschätzten nächsten Schläfchen (Standard: `30 Min` Vorlaufzeit), mit separatem Schalter für die abendliche Bettgehzeit.
- **CSV-Export & -Import:** Alle Kinder gemeinsam als UTF-8-CSV exportierbar und ohne Duplikate wieder importierbar (Merge).
- **Augenschonender Nachtmodus:** Material-3-Design mit gedämpftem Nachtmodus, Hellmodus oder automatischer System-Anpassung.

## Installation

Voraussetzung: **Android 8.0 (API 26)** oder neuer.

1. Lade die aktuelle APK über den Download-Link oben herunter ([`TrudelSleep-v1.0.2.apk`](https://github.com/RRothfeld/TrudelSleep/releases/latest/download/TrudelSleep-v1.0.2.apk)).
2. Öffne die heruntergeladene Datei auf deinem Android-Smartphone (z. B. über die Benachrichtigungsleiste oder die *Downloads*-App).
3. Erlaube beim ersten Mal – falls Android danach fragt – in den Einstellungen einmalig **„Installation aus dieser Quelle zulassen“** (z. B. für deinen Browser oder Dateimanager).
4. Tippe auf **Installieren** – fertig!

> **Updates:** Ab Version `1.0.2` werden alle offiziellen APKs mit demselben Release-Keystore signiert. Neuere Versionen kannst du einfach direkt über die bestehende App installieren – alle gespeicherten Schlafdaten bleiben dabei erhalten.

## Selbst bauen

Voraussetzungen: JDK 17+ (empfohlen JDK 21) und Android SDK (API 35).

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

### Projektstruktur

- `app/src/main/java/de/trudelsleep/app/data/` – Room-Datenbank, DataStore-Einstellungen, Repository
- `app/src/main/java/de/trudelsleep/app/domain/` – Schlaf-Prognose (`SleepPredictor`), CSV-Codec (`SleepCsvCodec`), 7-Tage-Timeline
- `app/src/main/java/de/trudelsleep/app/notifications/` – Erinnerungs-Scheduler (`ReminderScheduler`), BroadcastReceiver & Boot-Wiederherstellung
- `app/src/main/java/de/trudelsleep/app/widget/` – Skalierbares Jetpack-Glance-Widget (`1×1`–`4×1`) & Konfigurationsdialog
- `app/src/main/java/de/trudelsleep/app/ui/` – Material-3-Compose-Oberfläche (Heute, 7 Tage, Optionen)

## Lizenz

Dieses Projekt steht unter der [MIT-Lizenz](LICENSE).

## Hinweis zur KI-Nutzung

Diese App wurde transparent mit Unterstützung von KI entwickelt – konkret mit **Google Antigravity** (Agentic-Coding-Assistent von Google DeepMind auf Basis von **Gemini**). Konzeption, Funktionsumfang, Design-Abstimmung und Tests am Gerät wurden dabei menschlich gesteuert und geprüft.

