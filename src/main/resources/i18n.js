// i18n.js - Übersetzungen und t()-Helper
window.__LANG = undefined;
(function () {
  if (!window) return;
  // Sprachdaten
  window.I18N = {
    de: {
      brandSubtitle: 'Leichtes Web-Panel für deinen Minecraft-Server',
      liveWaiting: 'Warte auf Daten…',
      logout: 'Logout',
      onlinePlayers: 'Online-Spieler',
      manualRefresh: 'Manuell aktualisieren',
      noPlayersOnline: 'Keine Spieler online',
      server: 'Server',
      players: 'Spieler',
      tps1m: 'TPS (1m)',
      restartServer: 'Server neustarten',
      stopServer: 'Server stoppen',
      whitelist: 'Whitelist',
      whitelistEmpty: 'Keine Spieler auf der Whitelist',
      addPlayer: 'Spieler hinzufügen',
      bannedPlayers: 'Gebannte Spieler',
      bannedEmpty: 'Keine gebannten Spieler',
      operators: 'Operatoren',
      addOperator: 'Operator hinzufügen',
      operatorsEmpty: 'Keine Operatoren',
      console: 'Konsole',
      inputPlaceholder: 'Befehl eingeben und Enter drücken…',
      send: 'Senden',
      loginTitle: 'Anmelden',
      loginHint: 'Gib dein Dashboard-Passwort ein.',
      passwordPlaceholder: 'Passwort',
      loginButton: 'Login',
      loginError: 'Falsches Passwort',
      tokenTip: 'Tipp: Der Token bleibt lokal gespeichert.',
      setupTitle: 'Erstes Setup',
      setupHint: 'Das Standardpasswort ist aktiv. Bitte setze ein neues Passwort (nicht "YOUR_SECURE_PASSWORD").',
      newPasswordPlaceholder: 'Neues Passwort',
      repeatPlaceholder: 'Wiederholen',
      save: 'Speichern',
      setupNote: 'Hinweis: Das Passwort wird in der config.yml gespeichert.',
      offlineTitle: 'Verbindung unterbrochen',
      offlineDesc: 'Wir können den Server aktuell nicht erreichen. Prüfe die Verbindung oder versuche es erneut.',
      retry: 'Erneut versuchen',
      notLoggedIn: 'Nicht angemeldet',
      loggedOut: 'Abgemeldet',
      serverError: 'Server-Fehler',
      connInterrupted: 'Verbindung unterbrochen',
      setupRequired: 'Setup erforderlich',
      wl: 'Whitelist',
      operator: 'Operator',
      player: 'Spieler',
      reason: 'Grund',
      expiry: 'Ablauf',
      permanent: 'permanent',

      // Prompts / Confirms
      kickReasonPrompt: 'Kick-Grund (optional):',
      banConfirm: 'Spieler wirklich bannen?',
      banReasonPrompt: 'Ban-Grund (optional):',
      unbanConfirm: 'Spieler wirklich entbannen?',
      opConfirm: 'Diesem Spieler OP-Rechte geben?',
      deopConfirm: 'Diesem Spieler OP-Rechte entziehen?',
      stopConfirm: 'Bist du sicher? Der Server wird heruntergefahren.',
      stopOk: 'Server wird gestoppt…',
      stopErr: 'Fehler beim Stoppen',
      restartConfirm: 'Bist du sicher? Der Server wird neu gestartet.',
      restartOk: 'Server wird neu gestartet…',
      restartErr: 'Fehler beim Neustart',
      wlAddPrompt: 'Spielername für Whitelist:',
      wlRemoveConfirm: 'Spieler wirklich von der Whitelist entfernen?',

      // Setup language
      chooseLanguage: 'Sprache wählen',
      german: 'Deutsch',
      english: 'Englisch',
      setupNetworkError: 'Netzwerkfehler. Bitte später erneut versuchen.',
      setupPasswordMissing: 'Bitte beide Felder ausfüllen.',
      setupPasswordMismatch: 'Passwörter stimmen nicht überein.',
      setupPasswordDefault: 'Neues Passwort darf nicht das Standardpasswort sein.',
      setupSetPasswordError: 'Fehler beim Setzen des Passworts.'
    },
    en: {
      brandSubtitle: 'Lightweight web panel for your Minecraft server',
      liveWaiting: 'Waiting for data…',
      logout: 'Logout',
      onlinePlayers: 'Online players',
      manualRefresh: 'Refresh',
      noPlayersOnline: 'No players online',
      server: 'Server',
      players: 'Players',
      tps1m: 'TPS (1m)',
      restartServer: 'Restart server',
      stopServer: 'Stop server',
      whitelist: 'Whitelist',
      whitelistEmpty: 'No players on the whitelist',
      addPlayer: 'Add player',
      bannedPlayers: 'Banned players',
      bannedEmpty: 'No banned players',
      operators: 'Operators',
      addOperator: 'Add operator',
      operatorsEmpty: 'No operators',
      console: 'Console',
      inputPlaceholder: 'Type command and press Enter…',
      send: 'Send',
      loginTitle: 'Sign in',
      loginHint: 'Enter your dashboard password.',
      passwordPlaceholder: 'Password',
      loginButton: 'Login',
      loginError: 'Wrong password',
      tokenTip: 'Tip: The token is stored locally.',
      setupTitle: 'Initial setup',
      setupHint: 'The default password is active. Please set a new password (not "YOUR_SECURE_PASSWORD").',
      newPasswordPlaceholder: 'New password',
      repeatPlaceholder: 'Repeat',
      save: 'Save',
      setupNote: 'Note: The password is stored in config.yml.',
      offlineTitle: 'Connection lost',
      offlineDesc: 'We can\'t reach the server right now. Check the connection or try again.',
      retry: 'Retry',
      notLoggedIn: 'Not signed in',
      loggedOut: 'Logged out',
      serverError: 'Server error',
      connInterrupted: 'Connection interrupted',
      setupRequired: 'Setup required',
      wl: 'Whitelist',
      operator: 'Operator',
      player: 'Player',
      reason: 'Reason',
      expiry: 'Expiry',
      permanent: 'permanent',

      // Prompts / Confirms
      kickReasonPrompt: 'Kick reason (optional):',
      banConfirm: 'Really ban this player?',
      banReasonPrompt: 'Ban reason (optional):',
      unbanConfirm: 'Really unban this player?',
      opConfirm: 'Give OP to this player?',
      deopConfirm: 'Remove OP from this player?',
      stopConfirm: 'Are you sure? The server will shut down.',
      stopOk: 'Server is stopping…',
      stopErr: 'Failed to stop',
      restartConfirm: 'Are you sure? The server will restart.',
      restartOk: 'Server is restarting…',
      restartErr: 'Failed to restart',
      wlAddPrompt: 'Player name for whitelist:',
      wlRemoveConfirm: 'Really remove player from whitelist?',

      // Setup language
      chooseLanguage: 'Choose language',
      german: 'German',
      english: 'English',
      setupNetworkError: 'Network error. Please try again later.',
      setupPasswordMissing: 'Please fill both fields.',
      setupPasswordMismatch: 'Passwords do not match.',
      setupPasswordDefault: 'New password must not be the default password.',
      setupSetPasswordError: 'Failed to set password.'
    }
  };

  // t()-Funktion
  window.t = function (key) {
    try {
      const l = (window.__LANG || 'de').toLowerCase() === 'en' ? 'en' : 'de';
      const o = window.I18N && window.I18N[l];
      const d = window.I18N && window.I18N['de'];
      return (o && o[key]) || (d && d[key]) || key;
    } catch (e) {
      return key;
    }
  };
})();

