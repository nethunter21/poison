/* XX Crystal launcher UI. State lives in localStorage; the main process does accounts, mods and launching. */
(() => {
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => [...r.querySelectorAll(s)];
  const X = window.xx;
  const SCHEMA = window.XX_SCHEMA || { modules: [], palette: [] };

  // ------------------------------------------------------------ state
  const KEY = 'xx-crystal';
  const DEF = { mods: null, client: {}, clientStamp: '', preset: 'competitive', ram: 4096, jvmPreset: 'balanced', jvm: '',
    width: 1280, height: 720, fullscreen: false, closeOnLaunch: true, join: '', accent: 0, gameVersion: '1.21.4' };
  let S = { ...DEF };
  try { S = { ...DEF, ...JSON.parse(localStorage.getItem(KEY) || '{}') }; } catch { /* fresh */ }
  const save = () => { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch { /* ignore */ } };
  let CATALOG = [];
  let busy = false;

  const toast = (msg, bad) => {
    const t = $('#toast');
    t.textContent = msg; t.className = 'toast show' + (bad ? ' bad' : '');
    clearTimeout(toast.h); toast.h = setTimeout(() => (t.className = 'toast'), 3200);
  };
  const el = (tag, cls, html) => { const e = document.createElement(tag); if (cls) e.className = cls; if (html != null) e.innerHTML = html; return e; };
  const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  const sw = (on, locked) => `<button class="switch${on ? ' on' : ''}${locked ? ' locked' : ''}"></button>`;

  // ------------------------------------------------------------ accents
  const ACCENTS = [['#b45cff', '#ff3df0', '#3dd6ff'], ['#3dd6ff', '#7d8cff', '#b45cff'], ['#ff3b5c', '#ff8a3d', '#ffd23f'], ['#4dffa0', '#00e0b0', '#3dd6ff'], ['#ffd23f', '#ff8a00', '#ff3df0'], ['#ff8fc8', '#ffc2e0', '#b45cff']];
  function applyAccent() {
    const a = ACCENTS[S.accent] || ACCENTS[0];
    const r = document.documentElement.style;
    r.setProperty('--a1', a[0]); r.setProperty('--a2', a[1]); r.setProperty('--a3', a[2]);
  }
  function renderAccents() {
    const box = $('#accents'); box.innerHTML = '';
    ACCENTS.forEach((a, i) => {
      const b = el('button', i === S.accent ? 'active' : '');
      b.style.background = `linear-gradient(135deg, ${a[0]}, ${a[1]})`;
      b.onclick = () => { S.accent = i; save(); applyAccent(); renderAccents(); };
      box.append(b);
    });
  }

  // ------------------------------------------------------------ nav + window
  $$('.nav').forEach((b) => b.onclick = () => {
    $$('.nav').forEach((x) => x.classList.toggle('active', x === b));
    $$('.page').forEach((p) => p.classList.toggle('active', p.id === 'page-' + b.dataset.page));
  });
  $$('[data-win]').forEach((b) => b.onclick = () => X && X.window(b.dataset.win));
  $('#accountChip').onclick = () => $('.nav[data-page=settings]').click();

  // ------------------------------------------------------------ shards background
  (function shards() {
    const c = $('#shards'), g = c.getContext('2d');
    let W, H, items = [];
    const resize = () => {
      W = c.width = innerWidth * devicePixelRatio; H = c.height = innerHeight * devicePixelRatio;
      items = Array.from({ length: 26 }, () => ({ x: Math.random() * W, y: Math.random() * H, s: (6 + Math.random() * 18) * devicePixelRatio, v: (.15 + Math.random() * .35) * devicePixelRatio, r: Math.random() * 6, vr: (Math.random() - .5) * .004, a: .08 + Math.random() * .22 }));
    };
    resize(); addEventListener('resize', resize);
    const css = getComputedStyle(document.documentElement);
    (function frame() {
      g.clearRect(0, 0, W, H);
      const a1 = css.getPropertyValue('--a1').trim() || '#b45cff';
      for (const p of items) {
        p.y -= p.v; p.r += p.vr;
        if (p.y < -40) { p.y = H + 40; p.x = Math.random() * W; }
        g.save(); g.translate(p.x, p.y); g.rotate(Math.sin(p.r) * .4);
        g.globalAlpha = p.a;
        const grd = g.createLinearGradient(0, -p.s, 0, p.s);
        grd.addColorStop(0, '#ffffff'); grd.addColorStop(1, a1);
        g.fillStyle = grd;
        g.beginPath(); g.moveTo(0, -p.s * 1.5); g.lineTo(p.s * .7, 0); g.lineTo(0, p.s * 1.5); g.lineTo(-p.s * .7, 0); g.closePath(); g.fill();
        g.restore();
      }
      requestAnimationFrame(frame);
    })();
  })();

  // parallax tilt on the hero crystal
  addEventListener('mousemove', (e) => {
    const img = $('#crystal3d img');
    if (!img) return;
    const dx = (e.clientX / innerWidth - .5), dy = (e.clientY / innerHeight - .5);
    img.style.transform = `perspective(700px) rotateY(${dx * 16}deg) rotateX(${-dy * 16}deg)`;
  });

  // ------------------------------------------------------------ mods
  let modFilter = 'all';
  const enabledMods = () => CATALOG.filter((m) => m.lock || S.mods[m.slug]).map((m) => m.slug);
  let ICONS = {};
  function renderMods() {
    const g = $('#modGrid'); g.innerHTML = '';
    const catName = { cpvp: 'CRYSTAL PVP', fps: 'PERFORMANCE', core: 'CORE' };
    for (const m of CATALOG.filter((x) => modFilter === 'all' || x.cat === modFilter)) {
      const on = m.lock || S.mods[m.slug];
      const card = el('div', 'mod glass' + (on ? ' on' : ''));
      const icon = ICONS[m.slug] ? `style="background-image:url('${esc(ICONS[m.slug])}')"` : '';
      card.innerHTML = `<div class="ic" ${icon}>${ICONS[m.slug] ? '' : esc(m.name[0])}</div>
        <div class="body"><div class="name">${esc(m.name)}${m.tag ? `<span class="tag">${esc(m.tag)}</span>` : ''}${modFilter === 'all' ? `<span class="tag cat">${catName[m.cat]}</span>` : ''}</div>
        <div class="desc">${esc(m.desc)}${m.lock ? ' <i>Always on.</i>' : ''}</div></div>${sw(on, m.lock)}`;
      if (!m.lock) card.onclick = () => { S.mods[m.slug] = !S.mods[m.slug]; save(); renderMods(); renderStats(); renderQuick(); };
      g.append(card);
    }
  }
  $$('#modFilter button').forEach((b) => b.onclick = () => { modFilter = b.dataset.f; $$('#modFilter button').forEach((x) => x.classList.toggle('active', x === b)); renderMods(); });
  $('#modsReset').onclick = () => { S.mods = Object.fromEntries(CATALOG.map((m) => [m.slug, !!m.on])); save(); renderMods(); renderStats(); renderQuick(); toast('Mods reset to the recommended set'); };
  $('#openMods').onclick = () => X && X.openFolder('mods', S.gameVersion);

  // ------------------------------------------------------------ my mods (your own jars + Modrinth search)
  let USER = [];
  const vparts = (v) => String(v).replace(/[^0-9.].*$/, '').split('.').map((x) => +x || 0);
  const vcmp = (a, b) => { const x = vparts(a), y = vparts(b); for (let i = 0; i < 3; i++) if ((x[i] || 0) !== (y[i] || 0)) return (x[i] || 0) - (y[i] || 0); return 0; };
  /** Does a fabric.mod.json "minecraft" requirement accept this version? (covers the usual forms) */
  function fits(req, gv) {
    if (!req || /^\s*\*\s*$/.test(req)) return true;
    return req.split('||').some((alt) => alt.trim().split(/\s+/).filter(Boolean).every((t) => {
      const m = /^(>=|<=|>|<|=|~|\^)?\s*(.+)$/.exec(t); if (!m) return true;
      const op = m[1] || '', v = m[2].replace(/\.x$/, '');
      if (/[x*]/.test(m[2]) && !op) return gv.startsWith(m[2].replace(/\.?[x*].*$/, ''));
      const c = vcmp(gv, v);
      if (op === '>=') return c >= 0; if (op === '<=') return c <= 0; if (op === '>') return c > 0; if (op === '<') return c < 0;
      if (op === '~') return c >= 0 && vparts(gv)[1] === vparts(v)[1];
      if (op === '^') return c >= 0 && vparts(gv)[0] === vparts(v)[0];
      return v.split('.').length < 3 ? (gv === v || gv.startsWith(v + '.')) : c === 0;
    }));
  }
  function renderUser() {
    const list = $('#umList'); list.innerHTML = '';
    $('#umCount').textContent = USER.length ? `(${USER.length})` : '';
    if (!USER.length) { list.append(el('div', 'empty glass', 'No mods yet. Drop Fabric .jar files above, or browse Modrinth.')); return; }
    for (const m of [...USER].sort((a, b) => (a.dep - b.dep) || String(a.name).localeCompare(b.name))) {
      let badge;
      if (m.loader === 'quilt') badge = '<span class="badge bad">QUILT ONLY</span>';
      else if (m.loader === 'forge' || m.loader === 'neoforge') badge = '<span class="badge bad">FORGE · WON\'T LOAD</span>';
      else if (m.loader === 'unknown') badge = '<span class="badge warn">NOT A FABRIC MOD?</span>';
      else if (!m.mc || fits(m.mc, S.gameVersion)) badge = `<span class="badge ok">${esc(S.gameVersion)} ✓</span>`;
      else badge = `<span class="badge warn" title="Made for ${esc(m.mc)}. XX Crystal removes that version lock so it loads; if the game crashes, this mod is not compatible.">MADE FOR ${esc(m.mc.replace(/[<>=~^]/g, '').split(/\s|\|\|/)[0] || m.mc)} · FORCED</span>`;
      const card = el('div', 'um glass' + (m.enabled ? '' : ' off'));
      card.innerHTML = `<div class="ic" ${m.icon ? `style="background-image:url('${m.icon}')"` : ''}>${m.icon ? '' : esc((m.name || '?')[0])}</div>
        <div class="body"><div class="name">${esc(m.name || m.file)} ${badge}${m.dep ? '<span class="tag cat">DEPENDENCY</span>' : ''}</div>
        <div class="meta">${esc([m.version, m.id, m.file].filter(Boolean).join(' · '))}${m.description ? ' — ' + esc(m.description) : ''}</div></div>
        <div class="acts"><button class="ghost tiny" data-a="cfg">Config</button><button class="ghost tiny" data-a="rm">Remove</button>${sw(m.enabled)}</div>`;
      card.querySelector('[data-a=cfg]').onclick = () => X.openModConfig(m.ids && m.ids.length ? m.ids : [m.id || m.name], S.gameVersion);
      card.querySelector('[data-a=rm]').onclick = async () => { USER = await X.removeUserMod(m.file); renderUser(); renderStats(); toast(`Removed ${m.name}`); };
      card.querySelector('.switch').onclick = async () => { USER = await X.setUserMod(m.file, !m.enabled); renderUser(); renderStats(); };
      list.append(card);
    }
  }
  function afterAdd(r) {
    if (!r) return;
    USER = r.list || USER; renderUser(); renderStats();
    if (r.rejected && r.rejected.length) toast(r.rejected.map((x) => x.reason).join('  '), true);
    else if (r.added && r.added.length) toast(`Added ${r.added.map((x) => x.name).join(', ')}`);
  }
  const loadUser = async () => { if (!X) return; USER = await X.userMods(); renderUser(); renderStats(); };
  $('#umAdd').onclick = async () => X && afterAdd(await X.addModsDialog());
  $('#umDrop').onclick = $('#umAdd').onclick;
  $('#umFolder').onclick = () => X && X.openFolder('usermods');
  const drop = $('#umDrop');
  ['dragenter', 'dragover'].forEach((ev) => document.addEventListener(ev, (e) => { e.preventDefault(); if (ev === 'dragenter') drop.classList.add('over'); }));
  document.addEventListener('dragleave', (e) => { if (!e.relatedTarget) drop.classList.remove('over'); });
  document.addEventListener('drop', async (e) => {
    e.preventDefault(); drop.classList.remove('over');
    const files = [...(e.dataTransfer && e.dataTransfer.files || [])].map((f) => X.pathFor(f)).filter(Boolean);
    if (!files.length || !X) return;
    $('.nav[data-page=usermods]').click();
    afterAdd(await X.addModFiles(files));
  });
  $$('#umTabs button').forEach((b) => b.onclick = () => {
    $$('#umTabs button').forEach((x) => x.classList.toggle('active', x === b));
    $('#umInstalled').hidden = b.dataset.t !== 'installed'; $('#umBrowse').hidden = b.dataset.t !== 'browse';
    if (b.dataset.t === 'browse' && !$('#umResults').children.length) searchMods();
  });
  let qTimer;
  $('#umQuery').oninput = () => { clearTimeout(qTimer); qTimer = setTimeout(searchMods, 350); };
  async function searchMods() {
    if (!X) return;
    const g = $('#umResults');
    $('#umFor').textContent = `Fabric · ${S.gameVersion}`;
    g.innerHTML = '<div class="empty">Searching…</div>';
    const r = await X.searchMods($('#umQuery').value.trim(), S.gameVersion);
    g.innerHTML = '';
    if (!r.ok) { g.append(el('div', 'empty', 'Could not reach Modrinth: ' + esc(r.message))); return; }
    if (!r.hits.length) { g.append(el('div', 'empty', 'No Fabric mods found for ' + esc(S.gameVersion))); return; }
    const have = new Set(USER.map((u) => u.modrinth));
    const pack = new Set(CATALOG.map((m) => m.slug));
    for (const h of r.hits) {
      const owned = have.has(h.id), inPack = pack.has(h.slug);
      const c = el('div', 'mod glass');
      c.innerHTML = `<div class="ic" ${h.icon ? `style="background-image:url('${esc(h.icon)}')"` : ''}>${h.icon ? '' : esc(h.name[0])}</div>
        <div class="body"><div class="name">${esc(h.name)}</div><div class="desc">${esc(h.desc)}</div>
        <button class="ghost tiny inst" ${owned || inPack ? 'disabled' : ''}>${owned ? 'Installed' : inPack ? 'In the pack (Mods tab)' : 'Install'}</button></div>`;
      const btn = c.querySelector('.inst');
      btn.onclick = async () => {
        btn.disabled = true; btn.textContent = 'Installing…';
        const res = await X.installMod(h.id, S.gameVersion);
        if (!res.ok) { btn.disabled = false; btn.textContent = 'Install'; toast(res.message, true); USER = res.list || USER; return; }
        btn.textContent = 'Installed'; afterAdd(res);
      };
      g.append(c);
    }
  }

  // ------------------------------------------------------------ version
  function renderVersion(versions) {
    const s = $('#gameVersion');
    s.innerHTML = versions.map((v) => `<option${v === S.gameVersion ? ' selected' : ''}>${v}</option>`).join('');
    const note = () => {
      $('#versionNote').textContent = ['1.21.4', '1.21.5'].includes(S.gameVersion) ? '' : `On ${S.gameVersion} you get the mod pack + your mods. The XX Crystal in-game client (HUD, pop counter, R-Shift menu) runs on 1.21.4 and 1.21.5.`;
      $('#umFor').textContent = `Fabric · ${S.gameVersion}`;
    };
    s.onchange = () => { S.gameVersion = s.value; save(); note(); renderUser(); $('#umResults').innerHTML = ''; if (!$('#umBrowse').hidden) searchMods(); };
    note();
  }

  // ------------------------------------------------------------ client modules (written to xxcrystal-launcher.json)
  let clientFilter = 'crystal', clientQuery = '';
  const cmod = (id) => (S.client[id] = S.client[id] || {});
  const isOn = (m) => (S.client[m.id] && 'on' in S.client[m.id]) ? S.client[m.id].on : m.on;
  const val = (m, s) => { const c = S.client[m.id]; return c && c.s && s.id in c.s ? c.s[s.id] : s.def; };
  const touch = () => { S.clientStamp = new Date().toISOString(); save(); renderStats(); };
  function fmtNum(s, v) {
    const d = s.step >= 1 ? 0 : s.step < 0.1 ? 2 : 1;
    return Number(v).toFixed(d) + (s.unit || '');
  }
  function renderClient() {
    const g = $('#clientGrid'); g.innerHTML = '';
    const q = clientQuery.toLowerCase();
    const list = SCHEMA.modules.filter((m) => q ? (m.name + ' ' + m.desc).toLowerCase().includes(q) : m.cat === clientFilter);
    for (const m of list) {
      const on = isOn(m);
      const card = el('div', 'cm glass ' + (on ? 'on' : 'off'));
      const top = el('div', 'top', `<div class="t"><b>${esc(m.name)}</b><p>${esc(m.desc)}</p></div>${sw(on)}`);
      top.onclick = () => { cmod(m.id).on = !on; touch(); renderClient(); renderQuick(); };
      card.append(top);
      if (m.settings.length) {
        const sets = el('div', 'sets');
        for (const s of m.settings) {
          const row = el('div', 'set', `<span>${esc(s.label)}</span>`);
          const set = (v) => { const c = cmod(m.id); c.s = c.s || {}; c.s[s.id] = v; touch(); };
          const v = val(m, s);
          if (s.type === 'bool') {
            const b = el('button', 'switch' + (v ? ' on' : ''));
            b.onclick = () => { set(!v); renderClient(); };
            row.append(b);
          } else if (s.type === 'num') {
            const r = el('input'); r.type = 'range'; r.min = s.min; r.max = s.max; r.step = s.step; r.value = v;
            const out = el('span', 'val', fmtNum(s, v));
            const paint = () => r.style.setProperty('--p', ((r.value - s.min) / (s.max - s.min) * 100) + '%');
            paint();
            r.oninput = () => { out.textContent = fmtNum(s, r.value); paint(); };
            r.onchange = () => set(Number(r.value));
            row.append(r, out);
          } else if (s.type === 'mode') {
            const box = el('div', 'modes');
            for (const o of s.options) {
              const b = el('button', o === v ? 'active' : '', esc(o.replace(/-/g, ' ')));
              b.onclick = () => { set(o); renderClient(); };
              box.append(b);
            }
            row.append(box);
          } else if (s.type === 'color') {
            const box = el('div', 'swatches');
            for (const c of SCHEMA.palette) {
              const b = el('button', c.toLowerCase() === String(v).toLowerCase() ? 'active' : '');
              b.style.background = c; b.style.color = c;
              b.onclick = () => { set(c); renderClient(); };
              box.append(b);
            }
            row.append(box);
          }
          sets.append(row);
        }
        card.append(sets);
      }
      g.append(card);
    }
    if (!list.length) g.innerHTML = '<div class="empty">Nothing matches.</div>';
  }
  $$('#clientFilter button').forEach((b) => b.onclick = () => { clientFilter = b.dataset.f; clientQuery = ''; $('#clientSearch').value = ''; $$('#clientFilter button').forEach((x) => x.classList.toggle('active', x === b)); renderClient(); });
  $('#clientSearch').oninput = (e) => { clientQuery = e.target.value; renderClient(); };
  $('#clientReset').onclick = () => { S.client = {}; touch(); renderClient(); renderQuick(); toast('Client modules reset to defaults'); };
  function clientExport() {
    if (!S.clientStamp) return null;
    const modules = {};
    for (const m of SCHEMA.modules) {
      const c = S.client[m.id] || {};
      modules[m.id] = { on: 'on' in c ? c.on : m.on, s: Object.fromEntries(m.settings.map((s) => [s.id, val(m, s)])) };
    }
    return { exported: S.clientStamp, modules };
  }

  // ------------------------------------------------------------ quick toggles (mix of mods + client modules)
  const QUICK = [
    { kind: 'mod', id: 'marlow-crystal-optimizer', label: "Marlow's Crystal Optimizer", sub: 'No-delay crystals' },
    { kind: 'mod', id: 'anchor', label: 'Anchor Optimizer', sub: 'No-delay anchors' },
    { kind: 'client', id: 'pops', label: 'Totem Pop Counter', sub: 'Chat, nametags, HUD' },
    { kind: 'client', id: 'explosions', label: 'Clean Explosions', sub: 'See through the boom' },
    { kind: 'client', id: 'totempop', label: 'Small Totem Pops', sub: 'Animation & particles' },
    { kind: 'client', id: 'motionblur', label: 'Motion Blur', sub: 'Smooth camera' },
    { kind: 'mod', id: 'sodium', label: 'Sodium', sub: '2–5× FPS' },
    { kind: 'client', id: 'h_target', label: 'Target HUD', sub: 'HP, pops, armor' },
    { kind: 'client', id: 'killfx', label: 'Kill Effect', sub: 'Lightning on kills' },
  ];
  function renderQuick() {
    const g = $('#quickGrid'); g.innerHTML = '';
    for (const q of QUICK) {
      const m = q.kind === 'mod' ? CATALOG.find((x) => x.slug === q.id) : SCHEMA.modules.find((x) => x.id === q.id);
      if (!m) continue;
      const on = q.kind === 'mod' ? !!S.mods[q.id] : isOn(m);
      const it = el('div', 'qitem', `<div class="t"><b>${esc(q.label)}</b><small>${esc(q.sub)}</small></div>${sw(on)}`);
      it.onclick = () => {
        if (q.kind === 'mod') { S.mods[q.id] = !on; save(); renderMods(); } else { cmod(q.id).on = !on; touch(); renderClient(); }
        renderQuick(); renderStats();
      };
      g.append(it);
    }
  }

  // ------------------------------------------------------------ boost
  const PRESETS = [
    { id: 'competitive', em: '⚡', name: 'Competitive', desc: '8 chunks, no clouds, fast graphics, unlimited FPS. What crystal players run.' },
    { id: 'potato', em: '🥔', name: 'Potato', desc: '5 chunks, minimal particles, no smooth lighting. Weak laptops.' },
    { id: 'quality', em: '💎', name: 'Quality', desc: '12 chunks, fancy graphics, still no VSync or screen effects.' },
    { id: 'none', em: '✋', name: "Don't touch", desc: 'Keep whatever you set in game.' },
  ];
  function renderPresets() {
    const g = $('#presets'); g.innerHTML = '';
    for (const p of PRESETS) {
      const c = el('div', 'preset glass' + (S.preset === p.id ? ' active' : ''), `<div class="chk"><svg viewBox="0 0 24 24"><path d="M5 12l5 5 9-10"/></svg></div><div class="em">${p.em}</div><b>${p.name}</b><p>${p.desc}</p>`);
      c.onclick = () => { S.preset = p.id; save(); renderPresets(); renderStats(); };
      g.append(c);
    }
  }
  function bindBoost(total) {
    const ram = $('#ram');
    ram.max = Math.max(4096, Math.min(16384, Math.floor((total || 8192) * 0.75 / 256) * 256));
    const paint = () => { ram.style.setProperty('--p', ((ram.value - ram.min) / (ram.max - ram.min) * 100) + '%'); $('#ramVal').textContent = (ram.value / 1024).toFixed(ram.value % 1024 ? 1 : 0) + ' GB'; };
    ram.value = S.ram; paint();
    ram.oninput = () => { S.ram = +ram.value; paint(); save(); renderStats(); };
    $$('#jvmPreset button').forEach((b) => { b.classList.toggle('active', b.dataset.v === S.jvmPreset); b.onclick = () => { S.jvmPreset = b.dataset.v; save(); bindBoost(total); renderStats(); }; });
    $('#jvmArgs').value = S.jvm; $('#jvmArgs').oninput = (e) => { S.jvm = e.target.value; save(); };
    $('#width').value = S.width; $('#height').value = S.height;
    $('#width').onchange = (e) => { S.width = Math.max(640, +e.target.value || 1280); save(); };
    $('#height').onchange = (e) => { S.height = Math.max(360, +e.target.value || 720); save(); };
    for (const k of ['fullscreen', 'closeOnLaunch']) {
      const b = $('#' + k); b.classList.toggle('on', !!S[k]);
      b.onclick = () => { S[k] = !S[k]; save(); b.classList.toggle('on', S[k]); };
    }
  }

  // ------------------------------------------------------------ stats
  function renderStats() {
    const n = enabledMods().length;
    $('#statMods').textContent = n;
    const mine = USER.filter((m) => m.enabled).length;
    $('#statModsSub').textContent = mine ? `+ ${mine} of your own mods` : '+ dependencies, from Modrinth';
    $('#statPreset').textContent = (PRESETS.find((p) => p.id === S.preset) || PRESETS[0]).name;
    $('#statRam').textContent = (S.ram / 1024).toFixed(S.ram % 1024 ? 1 : 0) + ' GB';
    $('#statJvm').textContent = { balanced: 'Balanced G1 GC', lowend: 'Low-end G1 GC', zgc: 'Generational ZGC' }[S.jvmPreset];
    $('#statModules').textContent = SCHEMA.modules.filter(isOn).length + ' / ' + SCHEMA.modules.length;
  }

  // ------------------------------------------------------------ accounts
  /** Face + hat layer straight from the skin texture (no third-party head service). */
  function face(node, skin) {
    if (!skin || !/^https?:\/\/textures\.minecraft\.net\//.test(skin)) { node.style.backgroundImage = ''; node.classList.add('noskin'); return; }
    node.classList.remove('noskin');
    const u = `url("${skin.replace(/^http:/, 'https:')}")`;
    node.style.backgroundImage = `${u}, ${u}`;
  }
  async function renderAccounts() {
    if (!X) return;
    const v = await X.accounts();
    const list = $('#accounts'); list.innerHTML = '';
    const sel = v.accounts.find((a) => a.uuid === v.active);
    $('#accountName').textContent = sel ? sel.name : 'Sign in';
    face($('#accountHead'), sel && sel.skin);
    if (!v.accounts.length) list.innerHTML = '<div class="empty">No account yet. Add your Microsoft account to play.</div>';
    for (const a of v.accounts) {
      const row = el('div', 'acc' + (a.uuid === v.active ? ' sel' : ''), `<i class="face"></i><div class="t"><b>${esc(a.name)}</b><small>${a.uuid === v.active ? 'Selected' : 'Click to use'}</small></div>`);
      face(row.querySelector('.face'), a.skin);
      const out = el('button', 'ghost tiny', 'Sign out');
      out.onclick = async (e) => { e.stopPropagation(); await X.logout(a.uuid); renderAccounts(); };
      row.append(out);
      row.onclick = async () => { await X.select(a.uuid); renderAccounts(); };
      list.append(row);
    }
  }
  $('#addAccount').onclick = async () => {
    if (!X) return;
    const r = await X.login();
    if (r && r.ok === false) toast(r.message || 'Sign-in cancelled', true); else toast('Signed in');
    renderAccounts();
  };
  $$('[data-folder]').forEach((b) => b.onclick = () => X && X.openFolder(b.dataset.folder));

  // ------------------------------------------------------------ launch
  const logs = [];
  function setProgress(p) {
    $('#progress').classList.add('show');
    const f = p.total ? Math.min(1, p.done / p.total) : 0;
    $('#progressBar').style.width = (f * 100).toFixed(1) + '%';
    $('#progressText').textContent = p.text || '';
  }
  function parseJoin(s) {
    s = (s || '').trim();
    if (!s) return null;
    const m = /^([^:\s]+)(?::(\d+))?$/.exec(s);
    return m ? { host: m[1], port: +(m[2] || 25565) } : null;
  }
  $('#joinServer').value = S.join || '';
  $('#joinServer').oninput = (e) => { S.join = e.target.value; save(); };
  $('#playBtn').onclick = async () => {
    if (busy || !X) return;
    busy = true;
    $('#playBtn').classList.add('busy'); $('#playLabel').textContent = 'LAUNCHING';
    setProgress({ text: 'Preparing', done: 0, total: 1 });
    const res = await X.launch({
      mods: enabledMods(), client: clientExport(), videoPreset: S.preset === 'none' ? null : S.preset,
      ram: S.ram, jvm: S.jvm, jvmPreset: S.jvmPreset, width: S.width, height: S.height, fullscreen: S.fullscreen,
      closeOnLaunch: S.closeOnLaunch, server: parseJoin(S.join), gameVersion: S.gameVersion,
    });
    if (!res || !res.ok) {
      busy = false;
      $('#playBtn').classList.remove('busy'); $('#playLabel').textContent = 'PLAY';
      $('#progressText').textContent = 'Launch failed';
      toast((res && res.message) || 'Launch failed', true);
      $('#logs').classList.add('show');
      return;
    }
    $('#playLabel').textContent = 'PLAYING';
    if (res.mods && res.mods.missing && res.mods.missing.length) toast(`Skipped (no ${S.gameVersion} build): `  + res.mods.missing.join(', '));
  };
  if (X) {
    X.onProgress(setProgress);
    X.onLog((l) => { logs.push(l); if (logs.length > 400) logs.shift(); $('#logText').textContent = logs.join('\n'); $('#logText').scrollTop = 1e9; });
    X.onExit((p) => {
      busy = false;
      $('#playBtn').classList.remove('busy'); $('#playLabel').textContent = 'PLAY';
      $('#progressText').textContent = p && p.code ? `Game closed (code ${p.code})` : 'Game closed';
      if (p && p.code) {
        $('#logs').classList.add('show');
        const forced = USER.filter((m) => m.enabled && m.mc && !fits(m.mc, S.gameVersion));
        const crash = logs.slice(-200).join('\n');
        const suspect = USER.find((m) => m.enabled && (m.ids || []).some((id) => id && new RegExp(`\\b${id.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`).test(crash)));
        if (suspect) toast(`The game crashed. Likely cause: ${suspect.name}. Turn it off in My Mods.`, true);
        else if (forced.length) toast(`The game crashed. A mod made for another version may not work here: ${forced.map((m) => m.name).join(', ')}`, true);
      }
    });
  }
  $('#logsClose').onclick = () => $('#logs').classList.remove('show');

  // ------------------------------------------------------------ boot
  (async function boot() {
    applyAccent();
    const cat = X ? await X.catalog() : { mods: [], version: '1.21.4', versions: ['1.21.4'] };
    CATALOG = cat.mods;
    const versions = cat.versions || [cat.version];
    if (!versions.includes(S.gameVersion)) S.gameVersion = cat.version;
    renderVersion(versions);
    if (!S.mods) S.mods = Object.fromEntries(CATALOG.map((m) => [m.slug, !!m.on]));
    for (const m of CATALOG) if (!(m.slug in S.mods)) S.mods[m.slug] = !!m.on;
    save();
    const info = X ? await X.info() : {};
    $('#appVersion').textContent = info.version ? 'v' + info.version : '';
    renderMods(); renderClient(); renderPresets(); bindBoost(info.totalMem); renderQuick(); renderStats(); renderAccents(); renderAccounts();
    if (X) X.icons().then((i) => { ICONS = i || {}; renderMods(); });
    loadUser();
  })();
})();
