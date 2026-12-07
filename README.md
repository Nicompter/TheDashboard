# TheDashboard

A lightweight web dashboard for your Paper/Purpur Minecraft server. It runs an embedded HTTP server (JDK built-in, no extra libraries) and ships a single-page UI to manage players, view live logs, run console commands and control the server.

- 🇩🇪 Deutsch: [Übersicht](#-übersicht-deutsch)
- 🇬🇧 English: [Overview](#-overview-english)

---

## 🇩🇪 Übersicht (Deutsch)

### Funktionen
- Online-Spieler ansehen und verwalten: Kick, Ban, Unban, OP/Deop
- Gebannte Spieler (mit Grund und Ablauf) und Operatoren
- Whitelist an/aus und Spieler hinzufügen/entfernen
- Live-Konsole (latest.log) und Konsolenbefehle senden
- Server stoppen und neu starten
- TPS (1 Minute), Spielerzahl, Minecraft-Version
- Deutsch und Englisch

### Voraussetzungen
- Paper oder Purpur 1.21 – 26.x
- Java 21 (für 26.x verlangt Paper selbst Java 25)

### Installation
1. `TheDashboard-<version>.jar` nach `plugins/` kopieren und den Server starten.
2. **Beim ersten Start wird ein zufälliges Passwort erzeugt und in der Serverkonsole angezeigt.**
3. `http://<server-ip>:4646/` öffnen und mit diesem Passwort anmelden.
4. Danach verlangt das Dashboard ein eigenes Passwort (mindestens 8 Zeichen).

Passwort vergessen? In der Serverkonsole: `/thedashboard resetpassword` (Berechtigung `thedashboard.admin`, Standard: OP).

### Konfiguration (`plugins/TheDashboard/config.yml`)
```yaml
webserver:
  port: 4646
  bind: "0.0.0.0"        # "127.0.0.1" = nur lokal, z. B. hinter Reverse-Proxy
  trust-proxy: false     # true nur hinter einem Proxy, der X-Forwarded-For setzt
  password: ""           # hier eintragen + Neustart = neues Passwort (wird gehasht, Feld wird geleert)
  session-hours: 12      # Anmeldung läuft nach so vielen Stunden Inaktivität ab
  language: "de"         # "de" oder "en"
  # log-file: ""         # falls die Logs nicht unter logs/latest.log liegen
```

### Sicherheit
- Das Passwort wird nur als PBKDF2-Hash gespeichert, nie im Klartext.
- Nach dem Login gibt es ein zufälliges Sitzungs-Token mit Ablaufzeit; das Passwort selbst bleibt nicht im Browser.
- Nach 5 Fehlversuchen wird die IP gesperrt, mit jedem weiteren Fehlversuch länger (bis 15 Minuten).
- Alle Aktionen werden mit IP in der Serverkonsole protokolliert.
- Strenge Content-Security-Policy, keine Inline-Skripte.
- **Empfehlung:** Das Dashboard nicht ungeschützt ins Internet stellen. Besser `bind: "127.0.0.1"` und einen Reverse-Proxy (nginx, Caddy) mit HTTPS davor setzen, oder per Firewall/VPN beschränken. Ohne HTTPS gehen Passwort und Token unverschlüsselt über das Netz.

### REST-API
Anmelden mit `POST /auth/login`, danach bei jeder Anfrage `Authorization: Bearer <token>` mitsenden. Alle Anfragen und Antworten sind JSON. Fehler kommen als `{ "error": "<code>", "message": "..." }`.

| Methode | Pfad | Body | Beschreibung |
|---|---|---|---|
| GET | `/auth/status` | – | Sprache (ohne Login) |
| POST | `/auth/login` | `{ password }` | → `{ token, mustChangePassword }` (ohne Login) |
| POST | `/auth/logout` | – | Sitzung beenden |
| POST | `/auth/change-password` | `{ currentPassword, newPassword, language? }` | → neues `{ token }`, andere Sitzungen werden abgemeldet |
| POST | `/settings/language` | `{ language }` | `de` oder `en` |
| GET | `/state` | – | Spieler, Bans, Ops, Whitelist, TPS, Version |
| GET | `/logs?since=<id>` | – | Nur neue Logzeilen → `{ lines, last, reset }` |
| POST | `/command` | `{ cmd }` | Konsolenbefehl → `{ ok, known }` |
| POST | `/kick` | `{ name, reason? }` | |
| POST | `/ban` | `{ name, reason? }` | |
| POST | `/unban` | `{ name }` | |
| POST | `/op`, `/deop` | `{ name }` | |
| POST | `/whitelist/enable` | `{ enabled: true/false }` | |
| POST | `/whitelist/add`, `/whitelist/remove` | `{ name }` | |
| POST | `/stop`, `/restart` | – | |

Beispiel:
```bash
TOKEN=$(curl -s -X POST -H "Content-Type: application/json" -d '{"password":"<PW>"}' http://localhost:4646/auth/login | jq -r .token)
curl -H "Authorization: Bearer $TOKEN" http://localhost:4646/state
curl -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"cmd":"say Hallo"}' http://localhost:4646/command
```

### Build und Release
- Bauen: `./gradlew build` → `build/libs/TheDashboard-<version>.jar`
- Testserver: `./gradlew runServer -PtestMcVersion=1.21.11`
- Release: Auf GitHub ein Release mit Tag `v1.2` veröffentlichen. Der Workflow `.github/workflows/release.yml` baut dann und lädt nach Modrinth hoch (Secret `MODRINTH_TOKEN` nötig). Die Spielversionen stehen in `gradle.properties`.

### Fehlerbehebung
- „Port bereits belegt“: `webserver.port` ändern.
- 401: Sitzung abgelaufen, neu anmelden.
- 429: Zu viele Fehlversuche, kurz warten.
- Keine Logs: `webserver.log-file` setzen.

---

## 🇬🇧 Overview (English)

### Features
- View and manage online players: kick, ban, unban, op/deop
- Banned players (with reason and expiry) and operators
- Toggle whitelist, add/remove players
- Live console (latest.log) and console commands
- Stop and restart the server
- TPS (1 minute), player count, Minecraft version
- German and English UI

### Requirements
- Paper or Purpur 1.21 – 26.x
- Java 21 (Paper itself requires Java 25 for 26.x)

### Installation
1. Copy `TheDashboard-<version>.jar` into `plugins/` and start the server.
2. **On first start a random password is generated and printed in the server console.**
3. Open `http://<server-ip>:4646/` and sign in with it.
4. You will then be asked to choose your own password (at least 8 characters).

Forgot the password? In the server console: `/thedashboard resetpassword` (permission `thedashboard.admin`, default: op).

### Configuration
See the German section above; the keys are the same. Setting `password` and restarting sets a new password (it is hashed and the field is cleared).

### Security
- Password stored only as a PBKDF2 hash.
- Login returns a random, expiring session token; the password is not kept in the browser.
- IP lockout after 5 failed attempts, increasing up to 15 minutes.
- All actions are logged with the client IP in the server console.
- Strict Content Security Policy, no inline scripts.
- **Recommendation:** don't expose the dashboard directly. Use `bind: "127.0.0.1"` behind a reverse proxy with HTTPS, or restrict access by firewall/VPN.

### REST API
Sign in with `POST /auth/login`, then send `Authorization: Bearer <token>`. See the table in the German section.
