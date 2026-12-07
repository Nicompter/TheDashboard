# TheDashboard

Leichtes Web-Dashboard für deinen Paper-Minecraft-Server – verwalte Spieler, sieh Live-Logs, sende Konsolenbefehle und starte/stoppe den Server direkt im Browser.

— English below —

## 🇩🇪 Deutsch
TheDashboard ist ein schlankes Web-Panel, das direkt im Plugin läuft. Kein externer Webserver nötig.

### Highlights
- Online-Spieler ansehen (OP-Badge) und verwalten: Kick, Ban, Unban, OP/Deop
- Live-Konsole im Browser und Befehle an die Server-Konsole senden
- Server stoppen und neu starten
- Whitelist per Schalter aktivieren/deaktivieren und verwalten
- Live-TPS-Anzeige (1 Minute)
- Deutsch und Englisch

### Schnellstart
1) JAR nach plugins/ legen und Server starten
2) Das erzeugte Passwort aus der Serverkonsole kopieren
3) Im Browser öffnen: http://<server-ip>:4646/ und anmelden
4) Eigenes Passwort vergeben – fertig

Passwort vergessen? Konsole: `/thedashboard resetpassword`

### Kompatibilität
- Paper und Purpur 1.21 – 26.x

### Sicherheit
- Passwort nur als Hash gespeichert, Sitzungs-Tokens mit Ablauf
- Sperre nach mehreren Fehlversuchen, alle Aktionen werden in der Konsole protokolliert
- Empfohlen: `bind: "127.0.0.1"` und einen Reverse-Proxy mit HTTPS davor, oder Zugriff per Firewall beschränken

— — —

## 🇬🇧 English
TheDashboard is a lightweight web panel that runs inside the plugin. No external web server required.

### Highlights
- View and manage online players (OP badge): kick, ban, unban, op/deop
- Live console in the browser and console commands
- Stop and restart the server
- Whitelist toggle and management
- Live TPS display (1 minute)
- German and English UI

### Quick Start
1) Drop the JAR into plugins/ and start the server
2) Copy the generated password from the server console
3) Open http://<server-ip>:4646/ and sign in
4) Choose your own password – done

Forgot the password? Console: `/thedashboard resetpassword`

### Compatibility
- Paper and Purpur 1.21 – 26.x

### Security
- Password stored only as a hash, expiring session tokens
- Lockout after repeated failed logins, all actions logged in the console
- Recommended: `bind: "127.0.0.1"` behind a reverse proxy with HTTPS, or restrict access by firewall
