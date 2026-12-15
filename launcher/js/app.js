/* XX Client launcher UI. Plain DOM, no frameworks, nothing animating while idle. */
(function () {
  'use strict';
  const native = window.poisonNative || null;
  const SCHEMA = window.POISON_SCHEMA || {};
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => [...r.querySelectorAll(s)];
  const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const fmtTime = (s) => (s > 0 ? `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, '0')}` : '–');

  /* ------------------------------------------------------------ state */
  const OPT_JVM = '-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=40 -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20 -XX:G1HeapRegionSize=16M';
  const DEFAULT_SERVERS = [
    { name: 'Hypixel', host: 'mc.hypixel.net' },
    { name: 'Minemen Club', host: 'minemen.club' },
    { name: 'CubeCraft', host: 'play.cubecraft.net' },
  ];
  // same themes as the in-game menu (Palette.java)
  const THEMES = [
    ['xx', 'XX Signature', '#b45cff', '#ff3df0'], ['cyber', 'Cyberpunk', '#00e5ff', '#ff2e88'], ['mint', 'Mint', '#4dffb4', '#1ed98f'],
    ['poison', 'Poison', '#ff8a00', '#ff2e88'], ['toxic', 'Toxic', '#7cff00', '#00ffc8'], ['vapor', 'Vaporwave', '#a855f7', '#16c8ff'],
    ['gold', 'Gold Rush', '#ffd23f', '#ff8a00'], ['blood', 'Blood Moon', '#ff1744', '#ff6a3d'], ['ice', 'Glacier', '#7dd3fc', '#a5b4fc'],
    ['sakura', 'Sakura', '#ff8fc8', '#ffd1e8'], ['ocean', 'Deep Ocean', '#2ec5ff', '#2563eb'], ['mono', 'Monochrome', '#f2f2f2', '#8a8a8a'],
    ['rainbow', 'Prism', '#ff4d8d', '#4dd2ff'],
  ];
  const CATALOG = window.XX_CATALOG || [];
  const SLOTS = [['cape', 'Capes'], ['hat', 'Hats'], ['face', 'Face'], ['halo', 'Halos'], ['wings', 'Wings'], ['back', 'Back'], ['aura', 'Auras'], ['pet', 'Pets']];
  const RARITY = { Mythic: '255,61,240', Legendary: '255,176,32', Epic: '180,92,255', Rare: '46,197,255', Common: '154,163,173' };
  const DEFAULTS = {
    version: '1.21.4', other: '', ram: 3072, jvm: OPT_JVM, javaPath: '', width: 1280, height: 720, fullscreen: false,
    closeOnLaunch: false, theme: 'xx', servers: DEFAULT_SERVERS, join: '', cfgVersion: '',
  };
  let S;
  try { S = { ...DEFAULTS, ...JSON.parse(localStorage.getItem('poison.launcher') || '{}') }; } catch { S = { ...DEFAULTS }; }
  const save = () => { try { localStorage.setItem('poison.launcher', JSON.stringify(S)); } catch { /* storage off */ } };

  /* ------------------------------------------------------------ toasts */
  function toast(title, body = '', err = false) {
    const t = document.createElement('div');
    t.className = 'toast' + (err ? ' err' : '');
    t.innerHTML = `<b>${esc(title)}</b>${body ? `<span>${esc(body)}</span>` : ''}`;
    $('#toasts').append(t);
    setTimeout(() => t.remove(), err ? 6000 : 3200);
  }

  /* ------------------------------------------------------------ chrome */
  $$('[data-win]').forEach((b) => b.addEventListener('click', () => native && native.window(b.dataset.win)));
  function go(page) {
    $$('.nav').forEach((n) => n.classList.toggle('active', n.dataset.page === page));
    $$('.page').forEach((p) => p.classList.toggle('active', p.id === 'page-' + page));
    if (page === 'client') renderClient();
    if (page === 'music') loadSongs();
    if (page === 'locker') renderLocker();
  }
  $$('.nav').forEach((n) => n.addEventListener('click', () => go(n.dataset.page)));

  const rgb = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16)).join(',');
  function applyLook() {
    const t = THEMES.find((x) => x[0] === S.theme) || THEMES[0];
    const r = document.documentElement.style;
    r.setProperty('--accent', t[2]);
    r.setProperty('--accent2', t[3]);
    r.setProperty('--accent-rgb', rgb(t[2]));
    r.setProperty('--accent2-rgb', rgb(t[3]));
  }

  /** Write the same change into every version's config (cosmetics + theme are shared). */
  async function writeAll(id, patch) {
    for (const v of poisonVersions) {
      if (!(SCHEMA[v] || []).some((m) => m.id === id)) continue;
      if (native && native.writeConfig) await native.writeConfig(v, { [id]: patch });
    }
  }

  /* ------------------------------------------------------------ play */
  const NEWS = [
    'Rebranded to XX Client: full black, glowing themes',
    'Locker: 77 free cosmetics (capes, wings, halos, hats, pets, auras, crypto)',
    'New in-game menu (Right Shift) with Mods, Locker, Themes, Music',
    'Smoother 16-bit motion blur, 1.7 animations, held item position',
    '8 new skies, 4 new particle styles, weather + fullbright',
    'Search and download free songs right here, lyrics found automatically',
  ];
  let poisonVersions = Object.keys(SCHEMA);
  let account = { active: null, accounts: [] };

  const currentVersion = () => S.other || S.version;
  const isPoison = (v) => poisonVersions.includes(v);
  const loaderFor = (v) => (isPoison(v) ? 'Fabric' : 'Vanilla');

  function renderVersions() {
    const desc = { '1.21.4': 'Latest · Fabric', '1.8.9': 'PvP classic · Legacy Fabric', '1.7.10': 'Old-school · Legacy Fabric' };
    const order = ['1.21.4', '1.8.9', '1.7.10'].filter(isPoison).concat(poisonVersions.filter((v) => !['1.21.4', '1.8.9', '1.7.10'].includes(v)));
    $('#versions').innerHTML = order.map((v) => `<button type="button" class="ver ${!S.other && S.version === v ? 'active' : ''}" data-v="${v}">
      <em>XX CLIENT</em><b>${v}</b><small>${desc[v] || 'Fabric'}</small></button>`).join('');
    $$('.ver').forEach((b) => b.addEventListener('click', () => { S.version = b.dataset.v; S.other = ''; $('#otherVer').value = ''; save(); renderVersions(); updateLaunch(); }));
  }

  function renderServers() {
    const sel = $('#joinSel');
    sel.innerHTML = `<option value="">Don't join, open the menu</option>` + S.servers.map((s, i) => `<option value="${i}">${esc(s.name)} · ${esc(s.host)}</option>`).join('');
    sel.value = S.join;
    $('#servers').innerHTML = S.servers.map((s, i) => `<div class="srv">
        <div class="srv-meta"><b>${esc(s.name)}</b><span>${esc(s.host)}</span></div>
        <button type="button" class="btn sm" data-play="${i}">Play</button>
        <button type="button" class="x" data-del="${i}" aria-label="Remove">✕</button></div>`).join('') || '<p class="muted small">No servers yet.</p>';
    $$('[data-play]').forEach((b) => b.addEventListener('click', () => launch(S.servers[+b.dataset.play])));
    $$('[data-del]').forEach((b) => b.addEventListener('click', () => { S.servers.splice(+b.dataset.del, 1); S.join = ''; save(); renderServers(); }));
  }
  $('#joinSel').addEventListener('change', (e) => { S.join = e.target.value; save(); });
  $('#srvAddBtn').addEventListener('click', () => { $('#srvAdd').hidden = !$('#srvAdd').hidden; $('#srvName').focus(); });
  $('#srvSave').addEventListener('click', () => {
    const name = $('#srvName').value.trim(), host = $('#srvHost').value.trim().replace(/\s/g, '');
    if (!host) return;
    S.servers.push({ name: name || host, host });
    save(); renderServers();
    $('#srvName').value = $('#srvHost').value = ''; $('#srvAdd').hidden = true;
  });

  function updateLaunch() {
    const v = currentVersion();
    const busy = $('#launchBtn').classList.contains('busy');
    if (busy) return;
    $('#launchSub').textContent = !native ? 'desktop app only' : !account.active ? 'sign in first' : `${v} · ${isPoison(v) ? 'XX Client' : 'Vanilla'} · ${(S.ram / 1024).toFixed(1)} GB`;
  }

  function drawFace(url) {
    const c = $('#face'), g = c.getContext('2d');
    g.clearRect(0, 0, 8, 8);
    if (!url) { g.fillStyle = '#1a1f1d'; g.fillRect(0, 0, 8, 8); return; }
    const img = new Image();
    img.onload = () => { g.imageSmoothingEnabled = false; g.drawImage(img, 8, 8, 8, 8, 0, 0, 8, 8); g.drawImage(img, 40, 8, 8, 8, 0, 0, 8, 8); };
    img.src = url.replace(/^http:/, 'https:');
  }
  function renderAccount(a) {
    if (a && a.accounts) account = a;
    const cur = account.accounts.find((x) => x.uuid === account.active);
    $('#accName').textContent = cur ? cur.name : 'Not signed in';
    $('#msLogin').hidden = !!cur;
    $('#msAdd').hidden = !cur;
    $('#msLogout').hidden = !cur;
    const sel = $('#accSelect');
    sel.hidden = account.accounts.length < 2;
    sel.innerHTML = account.accounts.map((x) => `<option value="${x.uuid}" ${x.uuid === account.active ? 'selected' : ''}>${esc(x.name)}</option>`).join('');
    drawFace(cur && cur.skin);
    updateLaunch();
  }
  async function login() {
    $('#msLogin').disabled = $('#msAdd').disabled = true;
    const res = await native.login();
    $('#msLogin').disabled = $('#msAdd').disabled = false;
    renderAccount(res);
    if (res.ok) toast('Signed in', `Welcome, ${res.accounts.find((x) => x.uuid === res.active).name}`);
    else if (!/closed/i.test(res.message || '')) toast('Sign-in failed', res.message, true);
  }

  const STAGES = { auth: [0, 3], meta: [3, 5], java: [5, 30], assets: [30, 70], fabric: [70, 73], 'classes-custom': [73, 77], classes: [77, 88], natives: [88, 92], 'assets-copy': [92, 97], running: [100, 100] };
  async function launch(server) {
    const btn = $('#launchBtn');
    if (btn.classList.contains('busy')) return;
    if (!native) { toast('Desktop app only', 'Open XX Client to play.', true); return; }
    if (!account.active) { toast('Sign in first', 'Use "Sign in" with your Microsoft account.', true); return; }
    const v = currentVersion();
    if (!server && S.join !== '' && S.servers[+S.join]) server = S.servers[+S.join];
    let host = null, port = 25565;
    if (server) { const m = /^\[?([^\]]+?)\]?(?::(\d+))?$/.exec(server.host); host = m[1]; port = +(m[2] || 25565); }
    go('play');
    btn.classList.add('busy');
    $('#launchSub').textContent = 'starting…';
    $('#progress').hidden = false;
    $('#progErr').hidden = true;
    const set = (pct, text) => { $('#progFill').style.width = pct + '%'; $('#progPct').textContent = Math.round(pct) + '%'; if (text) $('#progText').textContent = text; };
    set(0, 'Preparing…');
    const off = native.onProgress((p) => {
      const [a, b] = STAGES[p.stage] || [90, 99];
      set(a + (b - a) * (p.total ? Math.min(1, p.done / p.total) : 0), p.total > 1 ? `${p.text} (${p.done}/${p.total})` : p.text);
    });
    let res;
    try {
      res = await native.launch({
        profile: { version: v, loader: loaderFor(v) },
        launcher: { ram: S.ram, jvm: S.jvm, javaPath: S.javaPath || 'auto', width: S.width, height: S.height, fullscreen: S.fullscreen, closeOnLaunch: S.closeOnLaunch },
        server: host ? { host, port } : null,
      });
    } catch (e) { res = { ok: false, message: String((e && e.message) || e) }; }
    off();
    if (res && res.ok) {
      set(100, 'Minecraft is running');
      if (audio && !audio.paused) audio.pause();
      setTimeout(() => { $('#progress').hidden = true; }, 2500);
      $('#launchSub').textContent = 'running';
    } else {
      set(0, 'Launch failed');
      $('#progErr').textContent = (res && res.message) || 'Unknown error';
      $('#progErr').hidden = false;
      btn.classList.remove('busy');
      updateLaunch();
    }
  }
  $('#launchBtn').addEventListener('click', () => launch());

  /* ------------------------------------------------------------ client config */
  const CATS = { render: 'Render', fx: 'Effects', anim: 'Animations', camera: 'Camera', hud: 'HUD', music: 'Music', crypto: 'Crypto', util: 'Utility', world: 'World', perf: 'Performance', cosmetic: 'Cosmetics' };
  let cfg = { modules: {} }, cfgCat = 'all', openMods = new Set(), pendingWrite = {}, writeTimer = 0;
  const cfgVersion = () => (isPoison(S.cfgVersion) ? S.cfgVersion : isPoison(S.version) ? S.version : poisonVersions[0]);

  function valueOf(mod, s) {
    const c = cfg.modules[mod.id];
    return c && c.s && c.s[s.id] !== undefined ? c.s[s.id] : s.def;
  }
  const isOn = (mod) => { const c = cfg.modules[mod.id]; return c && c.on !== undefined ? c.on : mod.on; };

  function queue(id, patch) {
    const cur = cfg.modules[id] || (cfg.modules[id] = { s: {} });
    const p = pendingWrite[id] || (pendingWrite[id] = {});
    if (patch.on !== undefined) { cur.on = p.on = patch.on; }
    if (patch.s) { cur.s = { ...(cur.s || {}), ...patch.s }; p.s = { ...(p.s || {}), ...patch.s }; }
    clearTimeout(writeTimer);
    const ver = cfgVersion();
    writeTimer = setTimeout(async () => {
      const changes = pendingWrite; pendingWrite = {};
      if (native && native.writeConfig) await native.writeConfig(ver, changes);
      $('#cfgNote').textContent = 'Saved. Applies the next time you start ' + ver + '.';
    }, 250);
  }

  async function renderClient() {
    const ver = cfgVersion();
    $('#cfgVersions').innerHTML = poisonVersions.map((v) => `<button type="button" class="${v === ver ? 'active' : ''}" data-cv="${v}">${v}</button>`).join('');
    $$('[data-cv]').forEach((b) => b.addEventListener('click', () => { S.cfgVersion = b.dataset.cv; save(); renderClient(); }));
    cfg = native && native.readConfig ? await native.readConfig(ver) : { modules: {} };
    $('#cfgNote').textContent = cfg.pending ? 'You have changes waiting. They apply the next time you start ' + ver + '.' : cfg.played ? 'Showing your current in-game settings. Changes apply on the next start.' : 'Defaults. Changes apply on the first start.';
    const mods = SCHEMA[ver] || [];
    const cats = [...new Set(mods.map((m) => m.cat))];
    if (cfgCat !== 'all' && !cats.includes(cfgCat)) cfgCat = 'all';
    $('#cats').innerHTML = [['all', 'All']].concat(cats.map((c) => [c, CATS[c] || c])).map(([c, n]) => `<button type="button" class="chip ${c === cfgCat ? 'active' : ''}" data-cat="${c}">${n}</button>`).join('');
    $$('[data-cat]').forEach((b) => b.addEventListener('click', () => { cfgCat = b.dataset.cat; renderClient(); }));
    renderMods();
  }

  function keyName(k) {
    if (k < 0) return '';
    if (k >= 65 && k <= 90) return String.fromCharCode(k);
    if (k >= 48 && k <= 57) return String(k - 48);
    return { 344: 'RShift', 340: 'LShift', 341: 'LCtrl', 342: 'LAlt', 258: 'Tab', 32: 'Space', 91: '[', 93: ']', 92: '\\' }[k] || '#' + k;
  }

  function renderMods() {
    const ver = cfgVersion(), q = $('#modSearch').value.trim().toLowerCase();
    const mods = (SCHEMA[ver] || []).filter((m) => (cfgCat === 'all' || m.cat === cfgCat) && (!q || (m.name + ' ' + m.desc).toLowerCase().includes(q)));
    $('#mods').innerHTML = mods.map((m) => {
      const c = cfg.modules[m.id];
      const key = c && c.key !== undefined ? c.key : m.key;
      return `<div class="mod ${isOn(m) ? 'on' : ''}" data-mod="${m.id}">
        <div class="mod-h"><div class="meta"><b>${esc(m.name)}</b>${key >= 0 && ver === '1.21.4' ? `<span class="key">${keyName(key)}</span>` : ''}<p>${esc(m.desc)}</p></div>
        <button type="button" class="switch ${isOn(m) ? 'on' : ''}" aria-label="Toggle ${esc(m.name)}"></button></div>
        ${m.settings.length && openMods.has(m.id) ? `<div class="mod-s">${m.settings.map((s) => settingHtml(m, s)).join('')}</div>` : ''}
      </div>`;
    }).join('') || '<p class="muted">Nothing matches.</p>';
    $$('.mod').forEach((el) => {
      const m = (SCHEMA[ver] || []).find((x) => x.id === el.dataset.mod);
      $('.switch', el).addEventListener('click', (e) => { e.stopPropagation(); queue(m.id, { on: !isOn(m) }); renderMods(); });
      $('.mod-h', el).addEventListener('click', () => { if (!m.settings.length) return; openMods.has(m.id) ? openMods.delete(m.id) : openMods.add(m.id); renderMods(); });
      $$('[data-s]', el).forEach((inp) => {
        const s = m.settings.find((x) => x.id === inp.dataset.s);
        if (s.type === 'mode') $$('button', inp).forEach((b) => b.addEventListener('click', () => { queue(m.id, { s: { [s.id]: b.dataset.o } }); renderMods(); }));
        else if (s.type === 'bool') inp.addEventListener('click', () => { queue(m.id, { s: { [s.id]: !valueOf(m, s) } }); renderMods(); });
        else if (s.type === 'num') {
          inp.addEventListener('input', () => { $('.num', inp.parentElement).textContent = fmtNum(+inp.value, s); });
          inp.addEventListener('change', () => queue(m.id, { s: { [s.id]: +inp.value } }));
        } else if (s.type === 'color') inp.addEventListener('change', () => queue(m.id, { s: { [s.id]: inp.value } }));
      });
    });
  }
  const fmtNum = (v, s) => (s.step >= 1 ? Math.round(v) : v.toFixed(2)) + (s.unit || '');
  function settingHtml(m, s) {
    const v = valueOf(m, s);
    let ctl;
    if (s.type === 'mode') ctl = `<div class="opts" data-s="${s.id}">${s.options.map((o) => `<button type="button" class="${o === v ? 'active' : ''}" data-o="${esc(o)}">${esc(o)}</button>`).join('')}</div>`;
    else if (s.type === 'bool') ctl = `<button type="button" class="switch ${v ? 'on' : ''}" data-s="${s.id}"></button>`;
    else if (s.type === 'num') ctl = `<input type="range" data-s="${s.id}" min="${s.min}" max="${s.max}" step="${s.step}" value="${v}" /><span class="num">${fmtNum(+v, s)}</span>`;
    else ctl = `<input type="color" data-s="${s.id}" value="${esc(v)}" />`;
    return `<div class="set"><label>${esc(s.name)}</label>${ctl}</div>`;
  }
  $('#modSearch').addEventListener('input', renderMods);

  // presets touch only modules that exist in the selected version
  const HEAVY = ['motionblur', 'screenglow', 'trail', 'aura', 'chinahat', 'itemglow', 'selfchams', 'itemchams', 'beatsync', 'arraylist', 'particles'];
  const PRESETS = {
    fps: { off: HEAVY, on: [], quality: 'low', sky: 'off' },
    balanced: { off: ['aura', 'beatsync'], on: ['screenglow', 'trail', 'itemglow', 'selfchams', 'particles'], quality: 'medium', sky: null },
    ultra: { off: [], on: HEAVY.concat(['jumpcircles', 'hitfx', 'killfx']), quality: 'ultra', sky: null },
  };
  $$('[data-preset]').forEach((b) => b.addEventListener('click', () => {
    const p = PRESETS[b.dataset.preset], mods = SCHEMA[cfgVersion()] || [];
    for (const m of mods) {
      if (p.off.includes(m.id)) queue(m.id, { on: false });
      if (p.on.includes(m.id)) queue(m.id, { on: true });
      for (const s of m.settings) if (s.id === 'quality' && s.options && s.options.includes(p.quality)) queue(m.id, { s: { quality: p.quality } });
      if (m.id === 'skybox' && p.sky === 'off') queue(m.id, { on: false });
    }
    $$('[data-preset]').forEach((x) => x.classList.toggle('active', x === b));
    renderMods();
    toast('Preset applied', `${b.querySelector('b').textContent} for ${cfgVersion()}`);
  }));

  /* ------------------------------------------------------------ music */
  let songs = [], selSong = null, audio = null, lrc = [], lyrLines = [];
  const busy = new Set();

  async function loadSongs() {
    if (!native || !native.music) return;
    songs = await native.music.list();
    renderSongs();
  }
  function renderSongs() {
    $('#dropHint').hidden = songs.length > 0;
    $('#songs').innerHTML = songs.map((s, i) => {
      const st = busy.has(s.file) ? 'busy' : s.lyrics;
      const label = { synced: 'Synced lyrics', approx: 'Lyrics (approx.)', none: 'No lyrics', busy: 'Searching…' }[st];
      return `<div class="song ${selSong === s.file ? 'sel' : ''}" data-i="${i}">
        <button type="button" class="icon-btn" data-act="play">${audio && audio.dataset.file === s.file && !audio.paused ? '❚❚' : '▶'}</button>
        <div class="meta"><b>${esc(s.title)}</b><span>${esc(s.artist || 'Unknown artist')}</span></div>
        <span class="badge ${st}">${label}</span>
        <span class="dur">${fmtTime(s.duration)}</span>
        <div class="acts"><button type="button" class="icon-btn" data-act="lyrics" title="Search lyrics again">↻</button><button type="button" class="icon-btn" data-act="del" title="Remove">✕</button></div>
      </div>`;
    }).join('');
    $$('.song').forEach((el) => {
      const s = songs[+el.dataset.i];
      el.addEventListener('click', (e) => {
        const act = e.target.closest('[data-act]');
        if (!act) return select(s);
        if (act.dataset.act === 'play') return play(s);
        if (act.dataset.act === 'lyrics') return findLyrics(s.file);
        if (act.dataset.act === 'del') return removeSong(s);
      });
    });
  }
  async function select(s) {
    selSong = s.file;
    $('#lyrTitle').textContent = s.title;
    const text = await native.music.lrc(s.file);
    lrc = parseLrc(text);
    $('#lyrState').textContent = { synced: 'synced', approx: 'approximate timing', none: '' }[s.lyrics] || '';
    $('#lyrBody').innerHTML = lrc.length ? lrc.map((l) => `<p>${esc(l.text) || '♪'}</p>`).join('') : `<p class="muted">${s.lyrics === 'none' ? 'No lyrics found online for this song. Rename it to "Artist - Title" and press ↻, or put a .lrc file next to it.' : ''}</p>`;
    lyrLines = $$('#lyrBody p');
    renderSongs();
  }
  function parseLrc(text) {
    const out = [];
    for (const line of String(text).split(/\r?\n/)) {
      const tags = [...line.matchAll(/\[(\d+):(\d+(?:\.\d+)?)\]/g)];
      const body = line.replace(/\[[^\]]*\]/g, '').trim();
      for (const t of tags) out.push({ t: +t[1] * 60 + +t[2], text: body });
    }
    return out.sort((a, b) => a.t - b.t);
  }
  function play(s) {
    if (audio && audio.dataset.file === s.file) { audio.paused ? audio.play() : audio.pause(); return; }
    if (audio) audio.pause();
    audio = new Audio('file:///' + encodeURI(s.file.replace(/\\/g, '/').replace(/^\/+/, '')).replace(/#/g, '%23').replace(/\?/g, '%3F'));
    audio.dataset.file = s.file;
    audio.volume = 0.7;
    audio.addEventListener('timeupdate', onTime);
    audio.addEventListener('play', syncPlayer);
    audio.addEventListener('pause', syncPlayer);
    audio.addEventListener('ended', syncPlayer);
    audio.play().catch(() => toast('Can\'t preview this file', '', true));
    $('#npTitle').textContent = s.title;
    $('#npArtist').textContent = s.artist || 'Unknown artist';
    if (selSong !== s.file) select(s);
  }
  function syncPlayer() {
    const on = audio && !audio.paused;
    $('#np').hidden = !audio;
    $('#player').hidden = !audio;
    $('#npToggle').textContent = $('#plToggle').textContent = on ? '❚❚' : '▶';
    renderSongs();
  }
  let lastIdx = -1;
  function onTime() {
    $('#plFill').style.width = (audio.duration ? (audio.currentTime / audio.duration) * 100 : 0) + '%';
    $('#plTime').textContent = fmtTime(audio.currentTime);
    if (audio.dataset.file !== selSong || !lrc.length) return;
    let idx = -1;
    for (let i = 0; i < lrc.length && lrc[i].t <= audio.currentTime + 0.15; i++) idx = i;
    if (idx === lastIdx) return;
    if (lyrLines[lastIdx]) lyrLines[lastIdx].classList.remove('now');
    lastIdx = idx;
    if (lyrLines[idx]) { lyrLines[idx].classList.add('now'); lyrLines[idx].scrollIntoView({ block: 'center', behavior: 'smooth' }); }
  }
  $('#npToggle').addEventListener('click', () => audio && (audio.paused ? audio.play() : audio.pause()));
  $('#plToggle').addEventListener('click', () => audio && (audio.paused ? audio.play() : audio.pause()));
  $('#plBar').addEventListener('click', (e) => { if (audio && audio.duration) { const r = e.currentTarget.getBoundingClientRect(); audio.currentTime = ((e.clientX - r.left) / r.width) * audio.duration; } });

  async function findLyrics(file, original) {
    busy.add(file); renderSongs();
    const r = await native.music.lyrics(file, original);
    busy.delete(file);
    const s = songs.find((x) => x.file === file);
    if (s) s.lyrics = r.status;
    renderSongs();
    if (!r.ok) toast('Lyrics search failed', r.message || 'Check your internet connection.', true);
    if (selSong === file && s) select(s);
    return r.status;
  }
  async function removeSong(s) {
    if (audio && audio.dataset.file === s.file) { audio.pause(); audio = null; syncPlayer(); }
    songs = await native.music.remove(s.file);
    if (selSong === s.file) { selSong = null; $('#lyrBody').innerHTML = '<p class="muted">Pick a song to see its lyrics.</p>'; $('#lyrTitle').textContent = 'Lyrics'; }
    renderSongs();
  }

  /** Decode anything Chromium can play and write it as 16-bit WAV, which every game version can play. */
  async function toWav(bytes) {
    const ctx = new AudioContext({ sampleRate: 44100 });
    try {
      const buf = await ctx.decodeAudioData(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength));
      const ch = Math.min(2, buf.numberOfChannels), n = buf.length;
      const out = new DataView(new ArrayBuffer(44 + n * ch * 2));
      const w = (o, s) => [...s].forEach((c, i) => out.setUint8(o + i, c.charCodeAt(0)));
      w(0, 'RIFF'); out.setUint32(4, 36 + n * ch * 2, true); w(8, 'WAVE'); w(12, 'fmt ');
      out.setUint32(16, 16, true); out.setUint16(20, 1, true); out.setUint16(22, ch, true); out.setUint32(24, 44100, true);
      out.setUint32(28, 44100 * ch * 2, true); out.setUint16(32, ch * 2, true); out.setUint16(34, 16, true);
      w(36, 'data'); out.setUint32(40, n * ch * 2, true);
      const data = [...Array(ch)].map((_, c) => buf.getChannelData(c));
      let o = 44;
      for (let i = 0; i < n; i++) for (let c = 0; c < ch; c++) { const v = Math.max(-1, Math.min(1, data[c][i])); out.setInt16(o, v < 0 ? v * 0x8000 : v * 0x7fff, true); o += 2; }
      return new Uint8Array(out.buffer);
    } finally { ctx.close(); }
  }

  async function addFiles(paths) {
    paths = paths.filter(Boolean);
    if (!paths.length) return;
    const r = await native.music.add(paths);
    const fresh = r.added.map((f) => ({ file: f }));
    for (const src of r.convert) {
      toast('Converting', src.split(/[\\/]/).pop());
      try {
        const wav = await toWav(await native.music.readFile(src));
        fresh.push({ file: await native.music.saveConverted(src, wav), original: src });
      } catch { toast('Unsupported audio', src.split(/[\\/]/).pop(), true); }
    }
    await loadSongs();
    if (fresh.length) toast(`Added ${fresh.length} song${fresh.length > 1 ? 's' : ''}`, 'Looking up lyrics…');
    for (const f of fresh) {
      const s = songs.find((x) => x.file === f.file);
      if (s && s.lyrics === 'none') await findLyrics(f.file, f.original);
    }
  }
  $('#musicAdd').addEventListener('click', async () => native && addFiles(await native.music.pick()));
  $('#musicFolder').addEventListener('click', () => native && native.openFolder('music'));
  const drop = $('#drop');
  ['dragenter', 'dragover'].forEach((ev) => drop.addEventListener(ev, (e) => { e.preventDefault(); drop.classList.add('over'); }));
  ['dragleave', 'drop'].forEach((ev) => drop.addEventListener(ev, () => drop.classList.remove('over')));
  drop.addEventListener('drop', (e) => { e.preventDefault(); if (native) addFiles([...e.dataTransfer.files].map((f) => native.pathFor(f))); });
  document.addEventListener('dragover', (e) => e.preventDefault());
  document.addEventListener('drop', (e) => e.preventDefault());

  /* ------------------------------------------------------------ locker */
  let lkSlot = 'cape', lkCfg = { modules: {} };
  const lkItem = (slot, id) => CATALOG.find((c) => c.slot === slot && c.id === id);
  const lkImg = (it) => `img/locker/${it.slot}-${it.id}.png`;
  function lkValue(slot) {
    const mods = SCHEMA[cfgVersion()] || [];
    const m = mods.find((x) => x.id === 'cosmetics');
    const s = m && m.settings.find((x) => x.id === slot);
    const c = lkCfg.modules.cosmetics;
    return c && c.s && c.s[slot] !== undefined ? c.s[slot] : s ? s.def : 'none';
  }
  async function renderLocker() {
    lkCfg = native && native.readConfig ? await native.readConfig(cfgVersion()) : { modules: {} };
    drawLocker();
  }
  function drawLocker() {
    const c = lkCfg.modules.cosmetics, mod = (SCHEMA[cfgVersion()] || []).find((x) => x.id === 'cosmetics');
    const on = c && c.on !== undefined ? c.on : mod ? mod.on : true;
    $('#lkOn').classList.toggle('on', on);
    $('#lkCount').textContent = CATALOG.length;
    $('#lkSlots').innerHTML = SLOTS.map(([k, n]) => `<button type="button" class="chip ${k === lkSlot ? 'active' : ''}" data-slot="${k}">${n}${lkValue(k) !== 'none' ? ' ●' : ''}</button>`).join('');
    $$('[data-slot]').forEach((b) => b.addEventListener('click', () => { lkSlot = b.dataset.slot; drawLocker(); }));
    const cur = lkValue(lkSlot);
    const items = CATALOG.filter((x) => x.slot === lkSlot);
    $('#lkTiles').innerHTML = `<button type="button" class="tile ${cur === 'none' ? 'on' : ''}" data-eq="none" style="--rc:120,120,130"><div class="pic"><div class="none"></div></div><b>None</b><small>unequip</small></button>` +
      items.map((it) => `<button type="button" class="tile ${cur === it.id ? 'on' : ''}" data-eq="${esc(it.id)}" style="--rc:${RARITY[it.rarity] || RARITY.Common}">
        <div class="pic"><img src="${lkImg(it)}" alt="" loading="lazy" /></div><b>${esc(it.name)}</b><small>${esc(it.rarity)} <em>· ${esc(it.theme)}</em></small></button>`).join('');
    $$('[data-eq]').forEach((b) => b.addEventListener('click', () => equip(lkSlot, b.dataset.eq)));
    const big = lkItem(lkSlot, cur) || lkItem('cape', lkValue('cape')) || SLOTS.map(([k]) => lkItem(k, lkValue(k))).find(Boolean);
    $('#lkBig').src = big ? lkImg(big) : '';
    $('#lkBig').hidden = !big;
    $('#lkEquipped').innerHTML = SLOTS.map(([k, n]) => { const it = lkItem(k, lkValue(k)); return it ? `<div class="eq" data-go="${k}"><img src="${lkImg(it)}" alt="" /><span>${n}</span><b>${esc(it.name)}</b></div>` : ''; }).join('') || '<p class="muted small">Nothing equipped.</p>';
    $$('[data-go]').forEach((e) => e.addEventListener('click', () => { lkSlot = e.dataset.go; drawLocker(); }));
  }
  function equip(slot, id) {
    const c = lkCfg.modules.cosmetics || (lkCfg.modules.cosmetics = { s: {} });
    c.s = { ...(c.s || {}), [slot]: id };
    drawLocker();
    writeAll('cosmetics', { s: { [slot]: id } });
  }
  $('#lkOn').addEventListener('click', () => {
    const c = lkCfg.modules.cosmetics || (lkCfg.modules.cosmetics = { s: {} });
    c.on = !$('#lkOn').classList.contains('on');
    drawLocker();
    writeAll('cosmetics', { on: c.on });
  });

  /* ------------------------------------------------------------ song search + playlist import */
  let stResults = [];
  const stState = new Map(); // key -> 'busy' | 'done' | 'miss'
  const stKey = (r) => r.source + ':' + r.ref;
  $$('[data-st]').forEach((b) => b.addEventListener('click', () => {
    $$('[data-st]').forEach((x) => x.classList.toggle('active', x === b));
    $('#stSearch').hidden = b.dataset.st !== 'search';
    $('#stPlaylist').hidden = b.dataset.st !== 'playlist';
    stResults = []; drawResults();
  }));
  function drawResults() {
    $('#stResults').innerHTML = stResults.map((r, i) => {
      if (r.miss) return `<div class="res miss"><div class="meta"><b>${esc(r.title)}</b><span>${esc(r.artist)}</span></div><span class="src">${r.pending ? 'looking…' : 'no free copy'}</span><span></span></div>`;
      const st = stState.get(stKey(r));
      return `<div class="res ${st === 'done' ? 'done' : ''}"><div class="meta"><b>${esc(r.title)}</b><span>${esc(r.artist || 'Unknown artist')}${r.want ? ' · for "' + esc(r.want) + '"' : ''}</span></div>
        <span class="src">${esc(r.source === 'archive' ? 'Internet Archive' : 'ccMixter')} · ${esc(r.license || '')}</span>
        <button type="button" class="btn sm" data-get="${i}" ${st ? 'disabled' : ''}>${st === 'busy' ? 'Getting…' : st === 'done' ? 'Added ✓' : 'Get'}</button></div>`;
    }).join('');
    $$('[data-get]').forEach((b) => b.addEventListener('click', () => getSong(stResults[+b.dataset.get])));
    $('#stGetAll').hidden = !stResults.some((r) => !r.miss && !stState.get(stKey(r)));
  }
  async function getSong(r) {
    if (!native || !native.store) return toast('Desktop app only', '', true);
    const k = stKey(r);
    if (stState.get(k)) return;
    stState.set(k, 'busy'); drawResults();
    const d = await native.store.download(r);
    if (!d.ok) { stState.delete(k); drawResults(); return toast('Download failed', d.message, true); }
    await addFiles([d.file]);
    native.store.cleanup(d.file);
    stState.set(k, 'done'); drawResults();
  }
  async function doSearch() {
    const q = $('#stQuery').value.trim();
    if (!q || !native || !native.store) return;
    $('#stGo').disabled = true; $('#stResults').innerHTML = '<p class="muted small">Searching…</p>';
    const r = await native.store.search(q);
    $('#stGo').disabled = false;
    stResults = r.results || [];
    if (!r.ok) toast('Search failed', r.message, true);
    drawResults();
    if (r.ok && !stResults.length) $('#stResults').innerHTML = '<p class="muted small">No free copies found. Try the artist name or a genre.</p>';
  }
  $('#stGo').addEventListener('click', doSearch);
  $('#stQuery').addEventListener('keydown', (e) => { if (e.key === 'Enter') doSearch(); });
  $('#stImport').addEventListener('click', async () => {
    if (!native || !native.store) return;
    const link = $('#stLink').value.trim();
    if (!link) return;
    $('#stImport').disabled = true;
    const p = await native.store.playlist(link);
    if (!p.ok) { $('#stImport').disabled = false; return toast('Import failed', p.message, true); }
    toast(`${p.name || 'Playlist'}: ${p.tracks.length} tracks`, 'Looking for free copies…');
    stResults = p.tracks.map((t) => ({ miss: true, pending: true, title: t.title, artist: t.artist }));
    drawResults();
    for (let i = 0; i < p.tracks.length; i++) {
      const m = await native.store.match(p.tracks[i]);
      stResults[i] = m.ok && m.item ? { ...m.item, want: p.tracks[i].title } : { miss: true, title: p.tracks[i].title, artist: p.tracks[i].artist };
      drawResults();
    }
    $('#stImport').disabled = false;
    const found = stResults.filter((r) => !r.miss).length;
    toast('Playlist checked', `${found} of ${p.tracks.length} tracks have a free copy.`);
  });
  $('#stGetAll').addEventListener('click', async () => { for (const r of stResults.slice()) if (!r.miss && !stState.get(stKey(r))) await getSong(r); });

  /* ------------------------------------------------------------ settings */
  function renderSettings() {
    const ram = $('#ram');
    ram.value = S.ram;
    const showRam = () => { $('#ramVal').textContent = (S.ram / 1024).toFixed(2).replace(/0$/, '') + ' GB'; };
    showRam();
    $('#ramHint').textContent = '(2–4 GB is best for PvP)';
    ram.addEventListener('input', () => { S.ram = +ram.value; showRam(); save(); updateLaunch(); });
    const bindText = (id, key, num) => { const el = $('#' + id); el.value = S[key]; el.addEventListener('change', () => { S[key] = num ? Math.max(+el.min || 0, +el.value || 0) : el.value.trim(); save(); }); };
    bindText('jvm', 'jvm'); bindText('javaPath', 'javaPath'); bindText('width', 'width', true); bindText('height', 'height', true);
    $('#jvmReset').addEventListener('click', () => { S.jvm = OPT_JVM; $('#jvm').value = OPT_JVM; save(); toast('Optimized Java arguments restored'); });
    const bindSwitch = (id, key, after) => { const el = $('#' + id); el.classList.toggle('on', !!S[key]); el.addEventListener('click', () => { S[key] = !S[key]; el.classList.toggle('on', S[key]); save(); after && after(); }); };
    bindSwitch('fullscreen', 'fullscreen'); bindSwitch('closeOnLaunch', 'closeOnLaunch');
    $('#themes').innerHTML = THEMES.map(([id, name, a, b]) => `<button type="button" class="theme ${id === S.theme ? 'active' : ''}" data-theme="${id}"><i style="background:linear-gradient(90deg,${a},${b});box-shadow:0 0 12px ${a}66"></i>${esc(name)}</button>`).join('');
    $$('[data-theme]').forEach((b) => b.addEventListener('click', () => {
      S.theme = b.dataset.theme; save(); applyLook();
      $$('[data-theme]').forEach((x) => x.classList.toggle('active', x === b));
      writeAll('theme', { s: { mode: S.theme } });
    }));
    $$('[data-folder]').forEach((b) => b.addEventListener('click', () => {
      if (!native) return;
      const v = currentVersion(), f = b.dataset.folder;
      native.openFolder(f === 'root' ? 'root' : f, f === 'root' ? null : v, loaderFor(v));
    }));
  }

  /* ------------------------------------------------------------ boot */
  async function boot() {
    applyLook();
    $('#news').innerHTML = NEWS.map((n) => `<li>${esc(n)}</li>`).join('');
    renderSettings();
    renderServers();
    if (native) {
      const info = await native.info();
      $('#appVersion').textContent = 'XX Client v' + info.version + ' · by @unsentlove.';
      $('#newsVer').textContent = 'v' + info.version;
      $('#gameDir').textContent = info.gameDir;
      if (Array.isArray(info.poisonFor) && info.poisonFor.length) poisonVersions = info.poisonFor.filter((v) => SCHEMA[v]).concat(info.poisonFor.filter((v) => !SCHEMA[v]));
      $('#msLogin').addEventListener('click', login);
      $('#msAdd').addEventListener('click', login);
      $('#msLogout').addEventListener('click', async () => renderAccount(await native.logout(account.active)));
      $('#accSelect').addEventListener('change', async (e) => renderAccount(await native.selectAccount(e.target.value)));
      renderAccount(await native.accounts());
      native.onExit(({ code }) => {
        $('#launchBtn').classList.remove('busy');
        updateLaunch();
        if (code) toast('Minecraft closed', `Exit code ${code}. See the instance's logs folder for details.`, true);
      });
      native.versions().then((vr) => {
        if (!vr.ok) return toast('Offline', 'Could not load the version list.', true);
        const sel = $('#otherVer');
        sel.innerHTML = '<option value="">Vanilla…</option>' + vr.versions.filter((v) => !isPoison(v)).map((v) => `<option>${v}</option>`).join('');
        sel.value = S.other;
      });
    } else {
      $('#appVersion').textContent = 'Preview (open the desktop app to play)';
    }
    if (!isPoison(S.version)) S.version = poisonVersions[0] || '1.21.4';
    $('#otherVer').addEventListener('change', (e) => { S.other = e.target.value; save(); renderVersions(); updateLaunch(); });
    renderVersions();
    updateLaunch();
  }
  boot();
})();
