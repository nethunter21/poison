/* XX Crystal — "My Mods": your own Fabric mods.
 *
 * Jars live in <root>/usermods and are copied into the instance on launch (and removed again when you disable them).
 * Every jar is read (fabric.mod.json, nested jars, icon) so the UI can show what it is, and so mods made for another
 * Minecraft version can be force-loaded: their minecraft / fabricloader / java requirements are dropped through
 * Fabric Loader's official dependency overrides (config/fabric_loader_dependencies.json).
 */
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

/* ------------------------------------------------------------------ tiny zip reader (central directory) */
function zipEntries(buf) {
  let eocd = -1;
  for (let i = buf.length - 22; i >= Math.max(0, buf.length - 65557); i--) if (buf.readUInt32LE(i) === 0x06054b50) { eocd = i; break; }
  if (eocd < 0) throw new Error('not a zip/jar file');
  const count = buf.readUInt16LE(eocd + 10);
  let p = buf.readUInt32LE(eocd + 16);
  const out = new Map();
  for (let n = 0; n < count && p + 46 <= buf.length; n++) {
    if (buf.readUInt32LE(p) !== 0x02014b50) break;
    const method = buf.readUInt16LE(p + 10), csize = buf.readUInt32LE(p + 20);
    const nl = buf.readUInt16LE(p + 28), el = buf.readUInt16LE(p + 30), cl = buf.readUInt16LE(p + 32);
    const off = buf.readUInt32LE(p + 42);
    out.set(buf.toString('utf8', p + 46, p + 46 + nl), { method, csize, off });
    p += 46 + nl + el + cl;
  }
  return out;
}
function zipRead(buf, e) {
  const nl = buf.readUInt16LE(e.off + 26), el = buf.readUInt16LE(e.off + 28);
  const data = buf.subarray(e.off + 30 + nl + el, e.off + 30 + nl + el + e.csize);
  return e.method === 8 ? zlib.inflateRawSync(data) : Buffer.from(data);
}
function parseLoose(text) {
  try { return JSON.parse(text); } catch { /* some mods have raw newlines/tabs inside strings */ }
  return JSON.parse(text.replace(/^﻿/, '').replace(/[\u0000-\u001f]+/g, ' '));
}

/** Read what a jar is. Never throws: unreadable files come back as loader 'unknown'. */
function inspect(file) {
  const info = { loader: 'unknown', id: null, name: path.basename(file, '.jar'), version: '', description: '', mc: '', ids: [], icon: '' };
  let buf;
  try { buf = fs.readFileSync(file); } catch { return info; }
  let ents;
  try { ents = zipEntries(buf); } catch { info.loader = 'invalid'; return info; }
  const fmj = ents.get('fabric.mod.json');
  if (fmj) {
    try {
      const j = parseLoose(zipRead(buf, fmj).toString('utf8'));
      info.loader = 'fabric';
      info.id = j.id || null;
      info.name = j.name || j.id || info.name;
      info.version = String(j.version || '');
      info.description = typeof j.description === 'string' ? j.description : '';
      const mc = j.depends && j.depends.minecraft;
      info.mc = Array.isArray(mc) ? mc.join(' || ') : (mc || '');
      if (info.id) info.ids.push(info.id);
      // nested (jar-in-jar) mods can carry their own version requirements
      for (const n of j.jars || []) {
        const e = n && n.file && ents.get(n.file);
        if (!e) continue;
        try {
          const inner = zipRead(buf, e), ie = zipEntries(inner).get('fabric.mod.json');
          if (ie) { const ij = parseLoose(zipRead(inner, ie).toString('utf8')); if (ij.id) info.ids.push(ij.id); }
        } catch { /* ignore broken nested jar */ }
      }
      let icon = typeof j.icon === 'string' ? j.icon : (j.icon && typeof j.icon === 'object' ? Object.values(j.icon).pop() : '');
      if (icon) {
        const ie = ents.get(icon.replace(/^\//, ''));
        if (ie && ie.csize < 400000) info.icon = 'data:image/png;base64,' + zipRead(buf, ie).toString('base64');
      }
    } catch { info.loader = 'fabric'; }
    return info;
  }
  if (ents.get('quilt.mod.json')) info.loader = 'quilt';
  else if (ents.get('META-INF/neoforge.mods.toml')) info.loader = 'neoforge';
  else if (ents.get('META-INF/mods.toml') || ents.get('mcmod.info')) info.loader = 'forge';
  return info;
}

/* ------------------------------------------------------------------ store */
const dir = (root) => path.join(root, 'usermods');
const indexFile = (root) => path.join(dir(root), 'index.json');

function load(root) {
  fs.mkdirSync(dir(root), { recursive: true });
  let list = [];
  try { list = JSON.parse(fs.readFileSync(indexFile(root), 'utf8')); } catch { list = []; }
  // drop entries whose file is gone, pick up jars dropped into the folder by hand
  list = list.filter((m) => fs.existsSync(path.join(dir(root), m.file)));
  for (const f of fs.readdirSync(dir(root))) {
    if (!/\.jar$/i.test(f) || list.some((m) => m.file === f)) continue;
    list.push({ file: f, enabled: true, added: Date.now(), ...inspect(path.join(dir(root), f)) });
  }
  return list;
}
function save(root, list) { fs.writeFileSync(indexFile(root), JSON.stringify(list, null, 1)); }

function uniqueName(root, name) {
  name = name.replace(/[\\/:*?"<>|]/g, '_');
  if (!/\.jar$/i.test(name)) name += '.jar';
  let out = name, i = 2;
  while (fs.existsSync(path.join(dir(root), out))) out = name.replace(/\.jar$/i, `-${i++}.jar`);
  return out;
}

/** Add jars from disk. Returns { added, rejected: [{name, reason}] }. */
function add(root, files, meta = {}) {
  const list = load(root);
  const added = [], rejected = [];
  for (const src of files) {
    const base = path.basename(src);
    const info = inspect(src);
    if (info.loader === 'invalid') { rejected.push({ name: base, reason: 'This file is not a mod (.jar) file.' }); continue; }
    if (info.loader === 'forge' || info.loader === 'neoforge') { rejected.push({ name: base, reason: `${info.name} is a ${info.loader === 'forge' ? 'Forge' : 'NeoForge'} mod. XX Crystal runs Fabric: get the Fabric version of this mod.` }); continue; }
    // same mod id already present: replace it (updating a mod)
    const same = info.id && list.find((m) => m.id === info.id);
    if (same) { fs.rmSync(path.join(dir(root), same.file), { force: true }); list.splice(list.indexOf(same), 1); }
    const file = uniqueName(root, base);
    fs.copyFileSync(src, path.join(dir(root), file));
    const entry = { file, enabled: true, added: Date.now(), ...info, ...meta };
    list.push(entry);
    added.push(entry);
  }
  save(root, list);
  return { added, rejected };
}

function addBuffer(root, name, buf, meta = {}) {
  const stage = path.join(dir(root), '.stage-' + Date.now());
  fs.mkdirSync(stage, { recursive: true });
  try {
    const staged = path.join(stage, path.basename(name));
    fs.writeFileSync(staged, buf);
    return add(root, [staged], meta);
  } finally { fs.rmSync(stage, { recursive: true, force: true }); }
}

function setEnabled(root, file, on) {
  const list = load(root);
  const m = list.find((x) => x.file === file);
  if (m) m.enabled = !!on;
  save(root, list);
  return list;
}
function remove(root, file) {
  const list = load(root).filter((m) => m.file !== file);
  fs.rmSync(path.join(dir(root), file), { force: true });
  save(root, list);
  return list;
}

/**
 * Jars the user dropped straight into an instance's mods folder (not installed by us) are moved into My Mods,
 * so they show up in the launcher and keep working on every version.
 */
function adopt(root, modsDir) {
  if (!fs.existsSync(modsDir)) return 0;
  let managed = [];
  try { managed = JSON.parse(fs.readFileSync(path.join(modsDir, '.xx-crystal-managed.json'), 'utf8')); } catch { managed = []; }
  const loose = fs.readdirSync(modsDir).filter((f) => /\.jar$/i.test(f) && !managed.includes(f) && f !== 'xx-crystal.jar');
  if (!loose.length) return 0;
  add(root, loose.map((f) => path.join(modsDir, f)));
  for (const f of loose) fs.rmSync(path.join(modsDir, f), { force: true });
  return loose.length;
}

/** The enabled, loadable jars (absolute paths + ids). */
function enabled(root) {
  return load(root).filter((m) => m.enabled && (m.loader === 'fabric' || m.loader === 'unknown'))
    .map((m) => ({ src: path.join(dir(root), m.file), file: m.file, ids: m.ids || [], name: m.name }));
}

/**
 * Let mods built for other versions load: drop their minecraft / loader / java version requirements.
 * Uses Fabric Loader's supported override file; the mod itself is never modified.
 */
function writeOverrides(gameDir, ids) {
  const file = path.join(gameDir, 'config', 'fabric_loader_dependencies.json');
  fs.mkdirSync(path.dirname(file), { recursive: true });
  let cur = { version: 1, overrides: {} };
  try { cur = JSON.parse(fs.readFileSync(file, 'utf8')); } catch { /* new */ }
  if (!cur.overrides || typeof cur.overrides !== 'object') cur.overrides = {};
  const mark = path.join(gameDir, 'config', '.xx-crystal-overrides.json');
  let ours = [];
  try { ours = JSON.parse(fs.readFileSync(mark, 'utf8')); } catch { ours = []; }
  for (const id of ours) delete cur.overrides[id];
  const next = [];
  for (const id of ids) {
    if (!id || cur.overrides[id]) continue; // the user's own override wins
    cur.overrides[id] = {
      '-depends': { minecraft: 'IGNORED', fabricloader: 'IGNORED', java: 'IGNORED' },
      '-breaks': { minecraft: 'IGNORED' },
    };
    next.push(id);
  }
  cur.version = 1;
  fs.writeFileSync(mark, JSON.stringify(next));
  if (!Object.keys(cur.overrides).length) { fs.rmSync(file, { force: true }); return; }
  fs.writeFileSync(file, JSON.stringify({ version: 1, overrides: cur.overrides }, null, 2));
}

module.exports = { inspect, load, save, add, addBuffer, setEnabled, remove, adopt, enabled, writeOverrides, dir };
