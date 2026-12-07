'use strict';

// ---------- Sprache ----------
(function () {
    const stored = localStorage.getItem('dashboardLang');
    const htmlLang = document.documentElement.lang;
    const base = (htmlLang === 'en') ? 'en' : 'de';
    window.__LANG = (stored === 'en' || stored === 'de') ? stored : base;
    document.documentElement.lang = window.__LANG;
})();

const $ = (id) => document.getElementById(id);

const TEXT_IDS = {
    brandSubtitle: 'brandSubtitle', logoutBtn: 'logout', changePwBtn: 'changePassword', liveText: 'liveWaiting',
    titleOnlinePlayers: 'onlinePlayers', manualRefreshBtn: 'manualRefresh', playersEmpty: 'noPlayersOnline',
    serverTitle: 'server', playersLabel: 'players', tps1mLabel: 'tps1m', restartBtn: 'restartServer',
    stopBtn: 'stopServer', whitelistTitle: 'whitelist', whitelistEmpty: 'whitelistEmpty', bannedTitle: 'bannedPlayers',
    bannedEmpty: 'bannedEmpty', opsTitle: 'operators', opsEmpty: 'operatorsEmpty', consoleTitle: 'console',
    sendBtn: 'send', loginTitle: 'loginTitle', loginHint: 'loginHint', loginBtn: 'loginButton', tokenTip: 'tokenTip',
    setupTitle: 'setupTitle', chooseLanguageLabel: 'chooseLanguage', savePwBtn: 'save', cancelPwBtn: 'cancel',
    setupNote: 'setupNote', offlineTitle: 'offlineTitle', offlineDesc: 'offlineDesc', retryBtn: 'retry'
};
const PLACEHOLDER_IDS = {
    cmdInput: 'inputPlaceholder', password: 'passwordPlaceholder', currentPassword: 'currentPasswordPlaceholder',
    newPassword: 'newPasswordPlaceholder', newPassword2: 'repeatPlaceholder'
};

function applyI18n() {
    for (const [id, key] of Object.entries(TEXT_IDS)) { const el = $(id); if (el) el.textContent = t(key); }
    for (const [id, key] of Object.entries(PLACEHOLDER_IDS)) { const el = $(id); if (el) el.placeholder = t(key); }
    $('addWlBtn').title = t('addPlayer');
    $('addOpBtn').title = t('addOperator');
    $('setupHint').textContent = t(forcedPasswordChange ? 'setupHintForced' : 'setupHint');
    document.documentElement.lang = window.__LANG || 'de';
    if (lastState) renderState(lastState);
}
function setLang(lang) {
    window.__LANG = (lang === 'en') ? 'en' : 'de';
    localStorage.setItem('dashboardLang', window.__LANG);
    applyI18n();
    highlightLang();
}
function highlightLang() {
    const l = window.__LANG || 'de';
    $('btnLangDe').classList.toggle('active', l === 'de');
    $('btnLangEn').classList.toggle('active', l === 'en');
}

// ---------- Zustand ----------
const POLL_INTERVAL_MS = 2000;
const LOG_POLL_MS = 1000;
const MAX_LOG_LINES = 2000;
const BLANK_IMG = 'data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw==';
let pollTimer = null;
let logTimer = null;
let lastPlayersKey = '';
let lastState = null;
let logCursor = 0;
let forcedPasswordChange = false;

function getToken() { return localStorage.getItem('dashboardSession'); }
function setToken(tok) { if (tok) localStorage.setItem('dashboardSession', tok); else localStorage.removeItem('dashboardSession'); }

// ---------- API ----------
class ApiError extends Error {
    constructor(status, code, message, retryAfter) { super(message); this.status = status; this.code = code; this.retryAfter = retryAfter; }
}

async function api(path, { method = 'GET', body, auth = true } = {}) {
    const headers = {};
    if (auth) {
        const tok = getToken();
        if (!tok) throw new ApiError(401, 'unauthorized', 'not logged in');
        headers['Authorization'] = 'Bearer ' + tok;
    }
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    let res;
    try {
        res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body), cache: 'no-store' });
    } catch (e) {
        throw new ApiError(0, 'network', String(e));
    }
    let data = null;
    try { data = await res.json(); } catch (_) { /* kein JSON */ }
    if (!res.ok) {
        const err = new ApiError(res.status, data && data.error || 'http_' + res.status, data && data.message || res.statusText, data && data.retryAfter);
        if (auth && res.status === 401) onSessionLost();
        if (auth && err.code === 'must_change_password') openChangePassword(true);
        throw err;
    }
    return data;
}

function errorText(err) {
    if (!err) return t('actionFailed');
    if (err.code === 'network') return t('connInterrupted');
    const key = 'err_' + err.code;
    const txt = t(key);
    if (txt !== key) return txt.replace('{s}', err.retryAfter != null ? err.retryAfter : '?');
    return t('actionFailed') + (err.message ? ': ' + err.message : '');
}

// ---------- Overlays ----------
function showOverlay(id, show) { $(id).classList.toggle('visible', !!show); }
function toggleOffline(show) {
    if ($('loginOverlay').classList.contains('visible') || $('setupOverlay').classList.contains('visible')) {
        showOverlay('offlineOverlay', false);
        return;
    }
    showOverlay('offlineOverlay', show);
}
function setLiveState(state, text) {
    const dot = $('liveDot');
    dot.classList.remove('ok', 'warn');
    if (state) dot.classList.add(state);
    $('liveText').textContent = text || '';
}
function showError(elId, text) { const el = $(elId); el.textContent = text || ''; el.style.display = text ? 'block' : 'none'; }

// ---------- Login / Logout ----------
async function login() {
    const pw = $('password').value;
    if (!pw) return;
    $('loginBtn').disabled = true;
    try {
        const data = await api('/auth/login', { method: 'POST', body: { password: pw }, auth: false });
        $('password').value = '';
        showError('loginError', '');
        setToken(data.token);
        showOverlay('loginOverlay', false);
        if (data.mustChangePassword) openChangePassword(true); else startPolling();
    } catch (e) {
        showError('loginError', errorText(e));
    } finally {
        $('loginBtn').disabled = false;
    }
}

async function logout() {
    try { await api('/auth/logout', { method: 'POST' }); } catch (_) { /* egal */ }
    setToken(null);
    onSessionLost();
    setLiveState('warn', t('loggedOut'));
}

function onSessionLost() {
    stopPolling();
    setToken(null);
    showOverlay('setupOverlay', false);
    showOverlay('offlineOverlay', false);
    showOverlay('loginOverlay', true);
    setLiveState('warn', t('notLoggedIn'));
}

// ---------- Passwort ändern ----------
function openChangePassword(forced) {
    forcedPasswordChange = forced === true;
    stopPollingIf(forcedPasswordChange);
    $('currentPassword').style.display = forcedPasswordChange ? 'none' : '';
    $('cancelPwBtn').style.display = forcedPasswordChange ? 'none' : '';
    $('setupHint').textContent = t(forcedPasswordChange ? 'setupHintForced' : 'setupHint');
    ['currentPassword', 'newPassword', 'newPassword2'].forEach(id => { $(id).value = ''; });
    showError('setupError', '');
    highlightLang();
    showOverlay('offlineOverlay', false);
    showOverlay('setupOverlay', true);
    if (forcedPasswordChange) setLiveState('warn', t('setupRequired'));
}
function stopPollingIf(cond) { if (cond) stopPolling(); }
function closeChangePassword() {
    if (forcedPasswordChange) return;
    showOverlay('setupOverlay', false);
}

async function setNewPassword() {
    const cur = $('currentPassword').value;
    const p1 = $('newPassword').value;
    const p2 = $('newPassword2').value;
    if (!p1 || !p2 || (!forcedPasswordChange && !cur)) return showError('setupError', t('setupPasswordMissing'));
    if (p1 !== p2) return showError('setupError', t('setupPasswordMismatch'));
    if (p1.length < 8) return showError('setupError', t('err_password_too_short'));
    $('savePwBtn').disabled = true;
    try {
        const data = await api('/auth/change-password', {
            method: 'POST',
            body: { currentPassword: cur, newPassword: p1, language: window.__LANG || 'de' }
        });
        setToken(data.token);
        localStorage.setItem('dashboardLang', window.__LANG || 'de');
        const wasForced = forcedPasswordChange;
        forcedPasswordChange = false;
        showOverlay('setupOverlay', false);
        if (!wasForced) alert(t('passwordChanged'));
        startPolling();
    } catch (e) {
        showError('setupError', errorText(e));
    } finally {
        $('savePwBtn').disabled = false;
    }
}

// ---------- Polling ----------
function startPolling() {
    stopPolling();
    setLiveState('ok', 'Live');
    fetchState();
    fetchLogs();
    pollTimer = setInterval(fetchState, POLL_INTERVAL_MS);
    logTimer = setInterval(fetchLogs, LOG_POLL_MS);
}
function stopPolling() {
    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
    if (logTimer) { clearInterval(logTimer); logTimer = null; }
}
function manualRefresh() { fetchState(); }
function retryConnect() { fetchState(); fetchLogs(); }

async function fetchState() {
    if (!getToken()) return;
    try {
        const state = await api('/state');
        lastState = state;
        renderState(state);
        setLiveState('ok', 'Live');
        $('lastUpdated').textContent = new Date().toLocaleTimeString();
        toggleOffline(false);
    } catch (e) {
        if (e.status === 401 || e.code === 'must_change_password') return;
        setLiveState('warn', e.code === 'network' ? t('connInterrupted') : t('serverError'));
        if (e.code === 'network') toggleOffline(true);
    }
}

// ---------- Darstellung (nur DOM-APIs, kein innerHTML mit Daten) ----------
function el(tag, props, ...children) {
    const e = document.createElement(tag);
    if (props) {
        for (const [k, v] of Object.entries(props)) {
            if (k === 'class') e.className = v;
            else if (k === 'style') e.style.cssText = v;
            else if (k === 'dataset') Object.assign(e.dataset, v);
            else e.setAttribute(k, v);
        }
    }
    for (const c of children) if (c != null) e.append(c);
    return e;
}

function avatar(name) {
    const img = el('img', { alt: '', src: 'https://mineskin.eu/helm/' + encodeURIComponent(name) + '/32.png' });
    img.addEventListener('error', () => { img.src = BLANK_IMG; }, { once: true });
    return el('div', { class: 'avatar' }, img);
}

function actionBtn(icon, title, action, name, danger) {
    return el('button', { class: 'icon-btn small' + (danger ? ' danger' : ''), title, dataset: { action, arg: name } }, icon);
}

function playerRow({ name, pill, pillTitle, subtitle, subtitleTitle, buttons, rowTitle }) {
    const nameLine = el('div', { style: 'font-weight:700; display:flex; gap:8px; align-items:center;' }, name);
    if (pill) nameLine.append(el('span', { class: 'pill', title: pillTitle || '' }, pill));
    const sub = el('div', { class: 'muted' }, subtitle || '');
    if (subtitleTitle) {
        sub.title = subtitleTitle;
        sub.style.cssText = 'max-width:520px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;';
    }
    const row = el('div', { class: 'player' },
        el('div', { class: 'player-info' }, avatar(name), el('div', null, nameLine, sub)),
        el('div', { class: 'player-actions' }, ...buttons));
    if (rowTitle) row.title = rowTitle;
    return row;
}

function renderList(wrapId, emptyId, items, makeRow) {
    const wrap = $(wrapId);
    wrap.replaceChildren(...(items || []).map(makeRow));
    $(emptyId).style.display = (items && items.length) ? 'none' : 'block';
}

function renderState(s) {
    const players = s.players || [];
    $('count').textContent = s.maxPlayers ? players.length + ' / ' + s.maxPlayers : String(players.length);
    $('tps1m').textContent = typeof s.tps === 'number' ? s.tps.toFixed(2) : '—';
    $('mcVersion').textContent = s.version ? 'Minecraft ' + s.version : '';

    renderList('players', 'playersEmpty', players, p => playerRow({
        name: p.name, pill: p.op ? 'OP' : null, pillTitle: t('operator'), subtitle: t('player'),
        buttons: [
            actionBtn('⚡', 'Kick', 'doKick', p.name),
            actionBtn('🔨', 'Ban', 'doBan', p.name, true),
            p.op ? actionBtn('🚫', 'Deop', 'doDeop', p.name) : actionBtn('⭐', 'Op', 'doOp', p.name)
        ]
    }));
    const key = players.map(p => p.name).join('|');
    if (key !== lastPlayersKey) {
        const wrap = $('players');
        wrap.style.transition = 'filter .2s ease, transform .2s ease';
        wrap.style.filter = 'brightness(1.1)';
        wrap.style.transform = 'scale(1.01)';
        setTimeout(() => { wrap.style.filter = ''; wrap.style.transform = ''; }, 180);
        lastPlayersKey = key;
    }

    renderList('banned', 'bannedEmpty', s.banned || [], b => {
        const expires = typeof b.expires === 'number' ? new Date(b.expires) : null;
        const reason = b.reason || '';
        return playerRow({
            name: b.name, pill: expires ? expires.toLocaleDateString() : 'perma', pillTitle: t('expiry'),
            subtitle: reason || '—', subtitleTitle: reason || ' ',
            rowTitle: t('reason') + ': ' + (reason || '—') + '\n' + t('expiry') + ': ' + (expires ? expires.toLocaleString() : t('permanent')),
            buttons: [actionBtn('♻️', t('unban'), 'doUnban', b.name)]
        });
    });

    renderList('ops', 'opsEmpty', s.ops || [], name => playerRow({
        name, pill: 'OP', pillTitle: t('operator'), subtitle: t('operator'),
        buttons: [actionBtn('🚫', 'Deop', 'doDeop', name)]
    }));

    const wl = s.whitelist || { enabled: false, players: [] };
    $('whitelistToggle').checked = !!wl.enabled;
    $('whitelistCard').style.display = wl.enabled ? '' : 'none';
    renderList('whitelist', 'whitelistEmpty', wl.players || [], name => playerRow({
        name, pill: t('wl'), pillTitle: t('whitelist'), subtitle: t('whitelist'),
        buttons: [actionBtn('🗑️', t('wlRemoveConfirm'), 'doWhitelistRemove', name)]
    }));
}

// ---------- Konsole ----------
function classify(line) {
    if (/\b(ERROR|SEVERE|FATAL)\b/.test(line)) return 'log-err';
    if (/\bWARN(ING)?\b/.test(line)) return 'log-warn';
    if (/\bDEBUG\b/.test(line)) return 'log-debug';
    return 'log-info';
}

async function fetchLogs() {
    if (!getToken()) return;
    let data;
    try {
        data = await api('/logs?since=' + logCursor);
    } catch (_) { return; }
    const box = $('console');
    const atBottom = Math.abs(box.scrollHeight - box.scrollTop - box.clientHeight) < 12;
    if (data.reset) box.replaceChildren();
    const frag = document.createDocumentFragment();
    for (const line of (data.lines || [])) {
        frag.append(el('div', { class: classify(line) }, line));
    }
    box.append(frag);
    while (box.childElementCount > MAX_LOG_LINES) box.firstElementChild.remove();
    logCursor = data.last || 0;
    if (atBottom || data.reset) box.scrollTop = box.scrollHeight;
}

async function sendCommand() {
    const input = $('cmdInput');
    const cmd = (input.value || '').trim();
    if (!cmd) return;
    try {
        const r = await api('/command', { method: 'POST', body: { cmd } });
        input.value = '';
        if (r && r.known === false) setLiveState('warn', t('unknownCommand'));
        setTimeout(fetchLogs, 300);
    } catch (e) {
        alert(errorText(e));
    }
}

// ---------- Aktionen ----------
async function playerAction(path, name, extra) {
    try {
        await api(path, { method: 'POST', body: Object.assign({ name }, extra || {}) });
    } catch (e) {
        if (e.status !== 401) alert(errorText(e));
    }
    fetchState();
}

function doKick(name) {
    const r = prompt(t('kickReasonPrompt'), '');
    if (r === null) return;
    playerAction('/kick', name, r ? { reason: r } : {});
}
function doBan(name) {
    if (!confirm(t('banConfirm'))) return;
    const r = prompt(t('banReasonPrompt'), '');
    if (r === null) return;
    playerAction('/ban', name, r ? { reason: r } : {});
}
function doUnban(name) { if (confirm(t('unbanConfirm'))) playerAction('/unban', name); }
function doOp(name) { if (confirm(t('opConfirm'))) playerAction('/op', name); }
function doDeop(name) { if (confirm(t('deopConfirm'))) playerAction('/deop', name); }
function addOpDialog() {
    const name = (prompt(t('addOperator') + ':', '') || '').trim();
    if (name) playerAction('/op', name);
}
function addWhitelistDialog() {
    const name = (prompt(t('wlAddPrompt'), '') || '').trim();
    if (name) playerAction('/whitelist/add', name);
}
function doWhitelistRemove(name) { if (confirm(t('wlRemoveConfirm'))) playerAction('/whitelist/remove', name); }

async function toggleWhitelist(enabled) {
    try {
        await api('/whitelist/enable', { method: 'POST', body: { enabled: !!enabled } });
    } catch (e) {
        if (e.status !== 401) alert(errorText(e));
    }
    fetchState();
}

async function confirmStop() {
    if (!confirm(t('stopConfirm'))) return;
    try { await api('/stop', { method: 'POST' }); alert(t('stopOk')); } catch (e) { alert(t('stopErr') + ': ' + errorText(e)); }
}
async function confirmRestart() {
    if (!confirm(t('restartConfirm'))) return;
    try { await api('/restart', { method: 'POST' }); alert(t('restartOk')); } catch (e) { alert(t('restartErr') + ': ' + errorText(e)); }
}

// ---------- Ereignisse (statt Inline-Handlern, wegen Content-Security-Policy) ----------
const ACTIONS = {
    login, logout, manualRefresh, retryConnect, sendCommand, confirmStop, confirmRestart,
    addOpDialog, addWhitelistDialog, setNewPassword, closeChangePassword, setLang,
    openChangePassword: () => openChangePassword(false),
    doKick, doBan, doUnban, doOp, doDeop, doWhitelistRemove
};

document.addEventListener('click', (ev) => {
    const target = ev.target.closest('[data-action]');
    if (!target) return;
    const fn = ACTIONS[target.dataset.action];
    if (fn) fn(target.dataset.arg);
});
$('whitelistToggle').addEventListener('change', (ev) => toggleWhitelist(ev.target.checked));
$('cmdInput').addEventListener('keydown', (ev) => { if (ev.key === 'Enter') sendCommand(); });
$('password').addEventListener('keydown', (ev) => { if (ev.key === 'Enter') login(); });
$('newPassword2').addEventListener('keydown', (ev) => { if (ev.key === 'Enter') setNewPassword(); });

// ---------- Start ----------
(async function init() {
    localStorage.removeItem('dashboardToken'); // altes Format (Klartext-Passwort) entfernen
    try {
        const status = await api('/auth/status', { auth: false });
        if (!localStorage.getItem('dashboardLang') && status && status.language) window.__LANG = status.language;
    } catch (_) { /* Offline-Overlay übernimmt bei Bedarf */ }
    applyI18n();
    highlightLang();
    if (getToken()) startPolling();
    else onSessionLost();
})();
