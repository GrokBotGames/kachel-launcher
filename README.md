# Kachel Launcher

Startbildschirm-App im Stil der Windows-Phone-Kacheln. Etappe 1 (v0.1.0).

Paketname: `de.grokbotgames.kachel`  
Mindest-Android: 8.0 (API 26)

## Installation (APK)

1. Lade die Datei `KachelLauncher-0.1.0.apk` aus den [Releases](https://github.com/GrokBotGames/kachel-launcher/releases) herunter.
2. Öffne die Datei auf dem Handy. Wenn Android nachfragt, erlaube einmal **Installation aus unbekannten Quellen** für die App, mit der du die Datei öffnest (Dateien, Chrome oder Edge).
3. Nach der Installation: **Einstellungen → Apps → Standard-Apps → Startbildschirm-App** (manchmal „Start-App“ oder „Launcher“) und **Kachel Launcher** wählen.
4. Ab dann erscheint die Kacheloberfläche bei jedem Druck auf die Home-Taste.

Die Zurück-Taste schließt den Launcher nicht, sondern kehrt zur ersten Kachelseite zurück.

## Bedienung

- **Nach links wischen:** alphabetische Liste aller Apps, mit Suche und Buchstaben-Sprung.
- **Nach rechts wischen:** weitere Kachelseiten (anlegen und entfernen über Langdruck auf eine freie Fläche).
- **Langdruck in der App-Liste:** App an die Startseite heften.
- **Langdruck auf eine Kachel:** Größe, Farbe, Transparenz, Beschriftung, Lösen, App-Info.
- **Langdruck auf eine freie Fläche:** Live-Kachel hinzufügen, anordnen, neue Seite, Einstellungen.
- Im Anordnen-Modus kannst du Kacheln verschieben; Lücken rücken automatisch nach, wenn das in den Einstellungen an ist.

Live-Kacheln in dieser Version: **Uhr & Datum**, **Fotos** (Diashow über die System-Fotoauswahl oder einen Ordner), **Akku**, **Kalender** (nächster Termin; Zugriff wird nur bei Verwendung angefragt).

## Sicherheit

> Sicherheit: keine Internet-Berechtigung · kein Tracking, keine Werbung · Daten bleiben auf dem Gerät · Berechtigungen nur nach deiner Freigabe.

- Keine Internet-Berechtigung, kein Tracking, keine Werbung, kein Firebase.
- Daten liegen nur auf dem Gerät (Layout und Einstellungen).
- Kalender-Zugriff nur, wenn du die Live-Kachel Kalender hinzufügst.
- Fotos über die Systemauswahl bzw. einen gewählten Ordner, ohne allgemeine Speicherberechtigung.
- Cloud-Backup der App-Daten ist ausgeschaltet.
- Layout und Einstellungen kannst du als JSON-Datei exportieren und wieder importieren.

## SHA-256 der APK

Version 0.1.0:

```
b3cc88c831f234210e933db8120f3c546b77529b076fde90da142f08a45001fd  KachelLauncher-0.1.0.apk
```

Größe: siehe Release. Du kannst die Summe unter Windows in PowerShell so prüfen:

```
Get-FileHash .\KachelLauncher-0.1.0.apk -Algorithm SHA256
```

## Bauen

Voraussetzungen: JDK 17 oder 21, Android SDK (compileSdk 35).

```bash
export ANDROID_HOME=/pfad/zum/android-sdk
./gradlew test
./gradlew assembleRelease bundleRelease
```

Die signierte APK liegt unter `app/build/outputs/apk/release/`. Der Play-Store-Bundle (AAB) unter `app/build/outputs/bundle/release/`.

Der Signing-Keystore liegt **außerhalb** des Repositories unter `/workspace/kachel-launcher-keys/` und darf nicht versioniert werden. Ohne diesen Schlüssel sind später keine Store-Updates unter derselben App-ID möglich.

## Lizenz

Apache License 2.0. Siehe `LICENSE`.
