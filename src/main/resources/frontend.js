(function () {
    const stored = localStorage.getItem('dashboardLang');
    const htmlLang = document.documentElement.lang;
    const base = (htmlLang === 'en') ? 'en' : 'de';
    window.__LANG = (stored === 'en' || stored === 'de') ? stored : base;
    document.documentElement.lang = window.__LANG;
})();
function applyI18n() {
    document.getElementById('brandSubtitle').textContent = t('brandSubtitle');
    document.getElementById('logoutBtn').textContent = t('logout');
    document.getElementById('liveText').textContent = t('liveWaiting');
    document.getElementById('titleOnlinePlayers').textContent = t('onlinePlayers');
    document.getElementById('manualRefreshBtn').textContent = t('manualRefresh');
    document.getElementById('playersEmpty').textContent = t('noPlayersOnline');
    document.getElementById('serverTitle').textContent = t('server');
    document.getElementById('playersLabel').textContent = t('players');
    document.getElementById('tps1mLabel').textContent = t('tps1m');
    document.getElementById('restartBtn').textContent = t('restartServer');
    document.getElementById('stopBtn').textContent = t('stopServer');
    document.getElementById('whitelistTitle').textContent = t('whitelist');
    document.getElementById('whitelistEmpty').textContent = t('whitelistEmpty');
    document.getElementById('bannedTitle').textContent = t('bannedPlayers');
    document.getElementById('bannedEmpty').textContent = t('bannedEmpty');
    document.getElementById('opsTitle').textContent = t('operators');
    document.getElementById('opsEmpty').textContent = t('operatorsEmpty');
    document.getElementById('consoleTitle').textContent = t('console');
    document.getElementById('cmdInput').placeholder = t('inputPlaceholder');
    document.getElementById('sendBtn').textContent = t('send');
    document.getElementById('loginTitle').textContent = t('loginTitle');
    document.getElementById('loginHint').textContent = t('loginHint');
    document.getElementById('password').placeholder = t('passwordPlaceholder');
    document.getElementById('loginBtn').textContent = t('loginButton');
    document.getElementById('loginError').textContent = t('loginError');
    document.getElementById('tokenTip').textContent = t('tokenTip');
    document.getElementById('setupTitle').textContent = t('setupTitle');
    document.getElementById('setupHint').textContent = t('setupHint');
    document.getElementById('chooseLanguageLabel').textContent = t('chooseLanguage');
    document.getElementById('newPassword').placeholder = t('newPasswordPlaceholder');
    document.getElementById('newPassword2').placeholder = t('repeatPlaceholder');
    document.getElementById('savePwBtn').textContent = t('save');
    document.getElementById('setupNote').textContent = t('setupNote');
    document.getElementById('offlineTitle').textContent = t('offlineTitle');
    document.getElementById('offlineDesc').textContent = t('offlineDesc');
    document.getElementById('retryBtn').textContent = t('retry');
    document.documentElement.lang = (window.__LANG || 'de');
}
function setLang(lang) { window.__LANG = (lang === 'en') ? 'en' : 'de'; localStorage.setItem('dashboardLang', window.__LANG); applyI18n(); highlightLang(); }
function highlightLang() {
    const l = (window.__LANG || 'de');
    document.getElementById('btnLangDe').classList.toggle('active', l === 'de');
    document.getElementById('btnLangEn').classList.toggle('active', l === 'en');
}


const POLL_INTERVAL_MS = 2000;
const LOG_POLL_MS = 1000;
let pollTimer = null;
let logTimer = null;
let lastPlayersHash = "";

function toggleOverlay(show) {
    const o = document.getElementById('loginOverlay');
    if (show) o.classList.add('visible'); else o.classList.remove('visible');
}

function toggleSetup(show) {
    const o = document.getElementById('setupOverlay');
    if (show) o.classList.add('visible'); else o.classList.remove('visible');
}

function toggleOffline(show) {
    const lo = document.getElementById('loginOverlay');
    const so = document.getElementById('setupOverlay');
    const oo = document.getElementById('offlineOverlay');
    // Wenn Login oder Setup sichtbar ist, Offline-Overlay verstecken
    if (lo.classList.contains('visible') || so.classList.contains('visible')) {
        oo.classList.remove('visible');
        return;
    }
    if (show) oo.classList.add('visible'); else oo.classList.remove('visible');
}

function setLiveState(state, text) {
    const dot = document.getElementById('liveDot');
    const tEl = document.getElementById('liveText');
    dot.classList.remove('ok', 'warn');
    if (state === 'ok') dot.classList.add('ok');
    if (state === 'warn') dot.classList.add('warn');
    tEl.textContent = text || '';
}

function login() {
    const token = document.getElementById('password').value.trim();
    if (!token) return;
    localStorage.setItem('dashboardToken', token);
    document.getElementById('password').value = '';
    document.getElementById('loginError').style.display = 'none';
    toggleOverlay(false);
    toggleOffline(false);
    startPolling();
}

function logout() {
    localStorage.removeItem('dashboardToken');
    stopPolling();
    setLiveState('warn', t('loggedOut'));
    toggleOffline(false);
    toggleOverlay(true);
}

function manualRefresh() { fetchPlayers(true); fetchBanned(true); fetchOps(true); fetchWhitelistStatus(true); fetchTPS(true); }

function startPolling() {
    stopPolling();
    setLiveState('ok', 'Live');
    fetchPlayers();
    fetchBanned();
    fetchOps();
    fetchWhitelistStatus();
    fetchTPS();
    fetchLogs();
    pollTimer = setInterval(() => { fetchPlayers(); fetchBanned(); fetchOps(); fetchWhitelistStatus(); fetchTPS(); }, POLL_INTERVAL_MS);
    logTimer = setInterval(fetchLogs, LOG_POLL_MS);
}

function stopPolling() {
    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
    if (logTimer) { clearInterval(logTimer); logTimer = null; }
}

async function fetchPlayers(isManual) {
    const token = localStorage.getItem('dashboardToken');
    if (!token) { stopPolling(); toggleOverlay(true); return; }
    try {
        const res = await fetch('/players', { headers: { 'Authorization': 'Bearer ' + token } });
        if (res.status === 401) {
            document.getElementById('loginError').style.display = 'block';
            logout();
            return;
        }
        if (!res.ok) {
            setLiveState('warn', t('serverError'));
            return;
        }
        const players = await res.json();
        renderPlayers(players);
        setLiveState('ok', 'Live');
        document.getElementById('lastUpdated').textContent = new Date().toLocaleTimeString();
        toggleOffline(false);
    } catch (e) {
        setLiveState('warn', t('connInterrupted'));
        toggleOffline(true);
    }
}

async function fetchTPS() {
    const token = localStorage.getItem('dashboardToken');
    if (!token) { return; }
    try {
        const res = await fetch('/tps', { headers: { 'Authorization': 'Bearer ' + token } });
        if (!res.ok) return;
        const data = await res.json();
        const v = typeof data.tps1m === 'number' ? Math.min(20, data.tps1m) : null;
        const el = document.getElementById('tps1m');
        el.textContent = v != null && !Number.isNaN(v) ? v.toFixed(2) : '—';
    } catch (_) { /* ignore */ }
}

async function fetchBanned() {
    const token = localStorage.getItem('dashboardToken');
    if (!token) { return; }
    try {
        const res = await fetch('/banned', { headers: { 'Authorization': 'Bearer ' + token } });
        if (!res.ok) return;
        const list = await res.json();
        renderBanned(list);
    } catch (_) { /* ignore */ }
}

async function fetchOps() {
    const token = localStorage.getItem('dashboardToken');
    if (!token) { return; }
    try {
        const res = await fetch('/ops', { headers: { 'Authorization': 'Bearer ' + token } });
        if (!res.ok) return;
        const list = await res.json();
        renderOps(list);
    } catch (_) { /* ignore */ }
}

// Whitelist
async function fetchWhitelistStatus() {
    const token = localStorage.getItem('dashboardToken');
    if (!token) return;
    try {
        const res = await fetch('/whitelist/status', { headers: { 'Authorization': 'Bearer ' + token } });
        if (!res.ok) return;
        const data = await res.json();
        const enabled = !!(data && data.enabled);
        const toggle = document.getElementById('whitelistToggle');
        const card = document.getElementById('whitelistCard');
        toggle.checked = enabled;
        card.style.display = enabled ? '' : 'none';
        if (enabled) { fetchWhitelistList(); }
    } catch (_) { /* ignore */ }
}
async function fetchWhitelistList() {
    const token = localStorage.getItem('dashboardToken');
    if (!token) return;
    try {
        const res = await fetch('/whitelist/list', { headers: { 'Authorization': 'Bearer ' + token } });
        if (!res.ok) return;
        const list = await res.json();
        renderWhitelist(list || []);
    } catch (_) { /* ignore */ }
}
function renderWhitelist(list) {
    const wrap = document.getElementById('whitelist');
    const empty = document.getElementById('whitelistEmpty');
    wrap.innerHTML = '';
    if (!list || list.length === 0) { empty.style.display = 'block'; return; }
    empty.style.display = 'none';
    list.forEach(nameRaw => {
        const name = String(nameRaw);
        const row = document.createElement('div');
        row.className = 'player';
        row.innerHTML = `
                    <div class="player-info">
                                <div class="avatar"><img alt="" src="https://mineskin.eu/helm/${encodeURIComponent(name)}/32.png" onerror="this.src='data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=='"></div>
                                <div>
                                    <div style="font-weight:700; display:flex; gap:8px; align-items:center;">
                                        ${name}
                                        <span class="pill" title="${t('whitelist')}">${t('wl')}</span>
                                    </div>
                                    <div class="muted">${t('whitelist')}</div>
                                </div>
                            </div>
                            <div class="player-actions">
                                <button class="icon-btn small" title="${t('wlRemoveConfirm')}" onclick="doWhitelistRemove('${encodeURIComponent(name)}')">🗑️</button>
                            </div>
                    `;
        wrap.appendChild(row);
    });
}
async function toggleWhitelist(enabled) {
    const token = localStorage.getItem('dashboardToken');
    const card = document.getElementById('whitelistCard');
    if (!token) { toggleOverlay(true); return; }
    try {
        await fetch('/whitelist/enable', {
            method: 'POST',
            headers: { 'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json' },
            body: JSON.stringify({ enabled: !!enabled })
        });
        if (enabled) { card.style.display = ''; fetchWhitelistList(); }
        else { card.style.display = 'none'; }
    } catch (_) { toggleOffline(true); }
}
function addWhitelistDialog() {
    const name = (prompt(t('wlAddPrompt'), '') || '').trim();
    if (!name) return;
    callPlayerEndpoint('/whitelist/add', encodeURIComponent(name));
    setTimeout(fetchWhitelistList, 300);
}
function doWhitelistRemove(name) {
    const ok = confirm(t('wlRemoveConfirm'));
    if (!ok) return;
    callPlayerEndpoint('/whitelist/remove', name);
    setTimeout(fetchWhitelistList, 300);
}

function hashList(arr) { return arr.map(p => typeof p === 'string' ? p : p.name).join('|'); }

function renderPlayers(players) {
    const wrap = document.getElementById('players');
    const empty = document.getElementById('playersEmpty');
    wrap.innerHTML = '';
    if (!players || players.length === 0) {
        empty.style.display = 'block';
        document.getElementById('count').textContent = '0';
        return;
    }
    empty.style.display = 'none';
    document.getElementById('count').textContent = String(players.length);
    const currentHash = hashList(players);
    const changed = currentHash !== lastPlayersHash;
    lastPlayersHash = currentHash;

    players.forEach(p => {
        const name = typeof p === 'string' ? p : p.name;
        const isOp = typeof p === 'object' && !!p.op;
        const row = document.createElement('div');
        row.className = 'player';
        row.innerHTML = `
                    <div class="player-info">
                                <div class="avatar"><img alt="" src="https://mineskin.eu/helm/${encodeURIComponent(name)}/32.png" onerror="this.src='data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=='"></div>
                                <div>
                                    <div style="font-weight:700; display:flex; align-items:center; gap:8px;">
                                        ${name}
                                        ${isOp ? `<span class="pill" title="${t('operator')}">OP</span>` : ''}
                                    </div>
                                    <div class="muted">${t('player')}</div>
                                </div>
                            </div>
                            <div class="player-actions">
                                <button class="icon-btn small" title="Kick" onclick="doKick('${encodeURIComponent(name)}')">⚡</button>
                                <button class="icon-btn small danger" title="Ban" onclick="doBan('${encodeURIComponent(name)}')">🔨</button>
                                ${isOp ? `<button class="icon-btn small" title="Deop" onclick="doDeop('${encodeURIComponent(name)}')">🚫</button>` : `<button class="icon-btn small" title="Op" onclick="doOp('${encodeURIComponent(name)}')">⭐</button>`}
                        </div>
                    `;
        wrap.appendChild(row);
    });

    if (changed) {
        wrap.style.transition = 'filter .2s ease, transform .2s ease';
        wrap.style.filter = 'brightness(1.1)';
        wrap.style.transform = 'scale(1.01)';
        setTimeout(() => { wrap.style.filter = ''; wrap.style.transform = ''; }, 180);
    }
}

function renderBanned(list) {
    const wrap = document.getElementById('banned');
    const empty = document.getElementById('bannedEmpty');
    wrap.innerHTML = '';
    if (!list || list.length === 0) { empty.style.display = 'block'; return; }
    empty.style.display = 'none';
    list.forEach(item => {
        const name = item && item.name ? item.name : String(item);
        const reason = item && item.reason ? item.reason : '';
        const expiresMs = (item && typeof item.expires === 'number') ? item.expires : null;
        const expiresTxt = expiresMs ? new Date(expiresMs).toLocaleString() : t('permanent');
        const title = `${t('reason')}: ${reason || '—'}
${t('expiry')}: ${expiresTxt}`;
        const row = document.createElement('div');
        row.className = 'player';
        row.title = title;
        row.innerHTML = `
                    <div class="player-info">
                                <div class="avatar"><img alt="" src="https://mineskin.eu/helm/${encodeURIComponent(name)}/32.png" onerror="this.src='data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=='"></div>
                                <div>
                                    <div style="font-weight:700; display:flex; gap:8px; align-items:center;">
                                        ${name}
                                        <span class="pill" title="${t('expiry')}">${expiresMs ? new Date(expiresMs).toLocaleDateString() : 'perma'}</span>
                                    </div>
                                    <div class="muted" style="max-width:520px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;" title="${reason ? reason.replace(/\\"/g, '&quot;') : ''}">${reason || '—'}</div>
                                </div>
                            </div>
                            <div class="player-actions">
                                <button class="icon-btn small" title="Entbannen" onclick="doUnban('${encodeURIComponent(name)}')">♻️</button>
                            </div>
                    `;
        wrap.appendChild(row);
    });
}

function renderOps(list) {
    const wrap = document.getElementById('ops');
    const empty = document.getElementById('opsEmpty');
    wrap.innerHTML = '';
    if (!list || list.length === 0) { empty.style.display = 'block'; return; }
    empty.style.display = 'none';
    list.forEach(nameRaw => {
        const name = String(nameRaw);
        const row = document.createElement('div');
        row.className = 'player';
        row.innerHTML = `
                    <div class="player-info">
                                <div class="avatar"><img alt="" src="https://mineskin.eu/helm/${encodeURIComponent(name)}/32.png" onerror="this.src='data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=='"></div>
                                <div>
                                    <div style="font-weight:700; display:flex; gap:8px; align-items:center;">
                                        ${name}
                                        <span class="pill" title="${t('operator')}">OP</span>
                                    </div>
                                    <div class="muted">${t('operator')}</div>
                                </div>
                            </div>
                            <div class="player-actions">
                                <button class="icon-btn small" title="Deop" onclick="doDeop('${encodeURIComponent(name)}')">🚫</button>
                            </div>
                    `;
        wrap.appendChild(row);
    });
}

function escapeHtml(s) {
    return (s || '').replace(/[&<>"']/g, function (ch) {
        switch (ch) {
            case '&': return '&amp;';
            case '<': return '&lt;';
            case '>': return '&gt;';
            case '"': return '&quot;';
            case "'": return '&#39;';
            default: return ch;
        }
    });
}
function classify(line) {
    if (/\\[(SEVERE|ERROR)\\]/.test(line)) return 'log-err';
    if (/\\bWARN(ING)?\\b|\\[WARN\\]/.test(line)) return 'log-warn';
    if (/\\bDEBUG\\b|\\[DEBUG\\]/.test(line)) return 'log-debug';
    return 'log-info';
}
async function fetchLogs() {
    const token = localStorage.getItem('dashboardToken');
    if (!token) { return; }
    try {
        const res = await fetch('/logs', { headers: { 'Authorization': 'Bearer ' + token } });
        if (!res.ok) return;
        const data = await res.json();
        const el = document.getElementById('console');
        const atBottom = Math.abs(el.scrollHeight - el.scrollTop - el.clientHeight) < 12;
        const lines = (data.lines || []);
        // Jede Zeile als farbigen Span + sichtbarer Zeilenumbruch ausgeben
        const html = lines.map(l => `<span class="${classify(l)}">${escapeHtml(l)}</span>`).join('<br>');
        el.innerHTML = html;
        if (atBottom) el.scrollTop = el.scrollHeight;
    } catch (_) { /* ignore */ }
}

async function sendCommand() {
    const token = localStorage.getItem('dashboardToken');
    const input = document.getElementById('cmdInput');
    const cmd = (input.value || '').trim();
    if (!token || !cmd) return;
    try {
        await fetch('/command', {
            method: 'POST',
            headers: { 'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json' },
            body: JSON.stringify({ cmd })
        });
        input.value = '';
        setTimeout(fetchLogs, 200);
    } catch (_) { toggleOffline(true); }
}

async function callPlayerEndpoint(path, name, extra) {
    const token = localStorage.getItem('dashboardToken');
    if (!token) { toggleOverlay(true); return; }
    name = decodeURIComponent(name);
    try {
        const params = Object.assign({ name }, extra || {});
        await fetch(path, {
            method: 'POST',
            headers: { 'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json' },
            body: JSON.stringify(params)
        });
        setTimeout(() => { fetchPlayers(); fetchBanned(); fetchOps(); }, 300);
    } catch (_) { toggleOffline(true); }
}

function doKick(name) {
    const r = prompt(t('kickReasonPrompt'), '');
    callPlayerEndpoint('/kick', name, r ? { reason: r } : {});
}
function doBan(name) {
    const ok = confirm(t('banConfirm'));
    if (!ok) return;
    const r = prompt(t('banReasonPrompt'), '');
    callPlayerEndpoint('/ban', name, r ? { reason: r } : {});
}
function doUnban(name) {
    const ok = confirm(t('unbanConfirm'));
    if (!ok) return;
    callPlayerEndpoint('/unban', name);
}
function doOp(name) {
    const ok = confirm(t('opConfirm'));
    if (!ok) return;
    callPlayerEndpoint('/op', name);
}
function doDeop(name) {
    const ok = confirm(t('deopConfirm'));
    if (!ok) return;
    callPlayerEndpoint('/deop', name);
}

// Dialog zum Hinzufügen eines Operators per Prompt
function addOpDialog() {
    const name = (prompt(t('addOperator') + ':', '') || '').trim();
    if (!name) return;
    callPlayerEndpoint('/op', encodeURIComponent(name));
}

async function confirmStop() {
    const ok = confirm(t('stopConfirm'));
    if (!ok) return;
    const token = localStorage.getItem('dashboardToken');
    if (!token) { toggleOverlay(true); return; }
    try {
        const res = await fetch('/stop', { headers: { 'Authorization': 'Bearer ' + token } });
        if (res.status === 200) alert(t('stopOk')); else alert(t('stopErr'));
    } catch (e) { toggleOffline(true); }
}

// Neuer: Neustart bestätigen und Endpoint aufrufen
async function confirmRestart() {
    const ok = confirm(t('restartConfirm'));
    if (!ok) return;
    const token = localStorage.getItem('dashboardToken');
    if (!token) { toggleOverlay(true); return; }
    try {
        const res = await fetch('/restart', { headers: { 'Authorization': 'Bearer ' + token } });
        if (res.status === 200) alert(t('restartOk')); else alert(t('restartErr'));
    } catch (e) { toggleOffline(true); }
}

function retryConnect() {
    // Sofort versuchen, Daten zu laden; Polling versucht es ohnehin weiter
    fetchPlayers(true);
    fetchBanned(true);
    fetchOps(true);
    fetchWhitelistStatus(true);
    fetchLogs();
}

async function checkAuthSetup() {
    try {
        const res = await fetch('/auth/status');
        if (!res.ok) return false;
        const data = await res.json();
        // Sprache aus Server übernehmen, sofern vorhanden oder aus localStorage
        const stored = localStorage.getItem('dashboardLang');
        const srvLang = (data && data.language) ? String(data.language) : null;
        if (stored) { setLang(stored); } else if (srvLang) { setLang(srvLang); } else { applyI18n(); }
        highlightLang();
        if (data && data.default) {
            // Setup erforderlich
            toggleSetup(true);
            toggleOverlay(false);
            setLiveState('warn', t('setupRequired'));
            return true;
        }
    } catch (_) { /* ignore, offline-Overlay kümmert sich wo nötig */ }
    return false;
}

async function setNewPassword() {
    const p1 = document.getElementById('newPassword').value.trim();
    const p2 = document.getElementById('newPassword2').value.trim();
    const err = document.getElementById('setupError');
    err.style.display = 'none';
    err.textContent = '';
    if (!p1 || !p2) { err.textContent = t('setupPasswordMissing'); err.style.display = 'block'; return; }
    if (p1 !== p2) { err.textContent = t('setupPasswordMismatch'); err.style.display = 'block'; return; }
    if (p1 === 'YOUR_SECURE_PASSWORD') { err.textContent = t('setupPasswordDefault'); err.style.display = 'block'; return; }
    try {
        const res = await fetch('/auth/set-password', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ newPassword: p1, language: (window.__LANG || 'de') })
        });
        if (res.ok) {
            // Auto-Login mit neuem Passwort
            localStorage.setItem('dashboardToken', p1);
            localStorage.setItem('dashboardLang', (window.__LANG || 'de'));
            document.getElementById('newPassword').value = '';
            document.getElementById('newPassword2').value = '';
            toggleSetup(false);
            toggleOverlay(false);
            toggleOffline(false);
            startPolling();
        } else {
            const txt = await res.text();
            err.textContent = txt || t('setupSetPasswordError');
            err.style.display = 'block';
        }
    } catch (e) {
        err.textContent = t('setupNetworkError');
        err.style.display = 'block';
        toggleOffline(true);
    }
}

// Init
(async function init() {
    await checkAuthSetup();
    const token = localStorage.getItem('dashboardToken');
    if (token) { toggleOverlay(false); startPolling(); }
    else { toggleOverlay(true); setLiveState('warn', t('notLoggedIn')); }
    applyI18n(); highlightLang();
})();

