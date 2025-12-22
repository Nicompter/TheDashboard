# TheDashboard

Leichtes Web-Dashboard für deinen Paper‑Minecraft‑Server – verwalte Spieler, sieh Live‑Logs, sende Konsolenbefehle und starte/stoppe den Server direkt im Browser.

— English below —

## 🇩🇪 Deutsch
TheDashboard ist ein schlankes Web‑Panel, das direkt im Plugin läuft. Kein externer Webserver nötig. Per Passwort‑Token sicher zugreifen und deinen Server bequem verwalten.

### Highlights
- Online‑Spieler ansehen (OP‑Badge) und verwalten: Kick, Ban, Unban, OP/Deop
- Live‑Konsole und Server‑Logs im Browser
- Befehle an die Server‑Konsole senden
- Server stoppen und neu starten (Paper)
- Modernes, reaktives UI – sofort einsatzbereit
- Whitelist per Schalter aktivieren/deaktivieren und verwalten (Spieler hinzufügen/entfernen)
- Live‑TPS‑Anzeige (1 Minute) im Panel

### Schnellstart
1) JAR nach plugins/ legen und Server starten
2) Im Browser öffnen: http://<server‑ip>:4646/
3) Beim ersten Start neues Passwort setzen (Setup‑Dialog)
4) Mit Passwort einloggen und loslegen

### Kompatibilität
- Paper 1.21.x
- Java 21

### Konfiguration (Basics)
- Port und Passwort in plugins/TheDashboard/config.yml (Standardport: 4646)
- Optional: webserver.logFile setzen, falls Logs nicht automatisch erkannt werden

### Sicherheit
- Unbedingt das Standardpasswort „YOUR_SECURE_PASSWORD“ ändern
- (optional) wenn öffentlich erreichbar: hinter Reverse Proxy, HTTPS aktivieren und per Firewall schützen

— — —

## 🇬🇧 English
TheDashboard is a lightweight web panel that runs inside the plugin. No external web server required. Access via a password token and manage your server from the browser.

### Highlights
- View and manage online players (OP badge): kick, ban, unban, op/deop
- Live console and server logs in the browser
- Send commands to the server console
- Stop and restart the server (Paper)
- Modern, responsive UI – works out of the box
- Whitelist toggle and management (add/remove players)
- Live TPS display (1‑minute) in the panel

### Quick Start
1) Drop the JAR into plugins/ and start the server
2) Open in your browser: http://<server‑ip>:4646/
3) On first run, set a new password (setup dialog)
4) Log in with the password and start managing

### Compatibility
- Paper 1.21.x
- Java 21

### Configuration (Basics)
- Port and password in plugins/TheDashboard/config.yml (default port: 4646)
- Optional: set webserver.logFile if logs aren’t detected automatically

### Security
- Change the default password “YOUR_SECURE_PASSWORD” immediately
- (optional) If exposed publicly: place behind a reverse proxy, enable HTTPS, and restrict via firewall
