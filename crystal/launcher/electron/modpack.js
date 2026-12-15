/* XX Crystal — curated crystal PvP mod list, resolved live from Modrinth.
 *
 * Every mod is downloaded from Modrinth's CDN at its latest Fabric build for the target version,
 * SHA-1 verified, cached once in <root>/modcache and copied into the instance's mods folder.
 * Required dependencies are resolved recursively. Only files we installed are ever removed:
 * the user's own jars in the mods folder are left alone.
 */
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { fetchJson, fetchBuffer, pool } = require('./net');

const API = 'https://api.modrinth.com/v2';
const GAME_VERSION = '1.21.4';
/** Versions the launcher can start. The XX Crystal in-game client is built for 1.21.4; newer ones run the mod pack + your mods. */
const VERSIONS = ['1.21.4', '1.21.5', '1.21.6', '1.21.7', '1.21.8'];
const usermods = require('./usermods');
const UA = { 'User-Agent': 'xx-crystal-launcher/1.0 (modpack manager)' };

/*
 * The list. `on` = default state. `lock` = always installed (the client depends on it).
 * Chosen from what top crystal players and popular CPvP packs run; every entry is allowed on
 * the big CPvP servers (no automation, no hacks).
 */
const CATALOG = [
  // ---- core
  { slug: 'fabric-api', name: 'Fabric API', cat: 'core', lock: true, desc: 'Required by almost every mod.' },
  { slug: 'modmenu', name: 'Mod Menu', cat: 'core', on: true, desc: 'See and configure your mods in game.' },

  // ---- crystal pvp
  { slug: 'marlow-crystal-optimizer', name: "Marlow's Crystal Optimizer", cat: 'cpvp', on: true, tag: 'MUST HAVE',
    desc: 'Removes the crystal the instant you hit it, so you place the next one without waiting for the server. The #1 crystal mod.' },
  { slug: 'anchor', name: 'Anchor Optimizer', cat: 'cpvp', on: true,
    desc: 'Same idea for respawn anchors: charge and blow anchors with no server delay.' },
  { slug: 'shield-statuses', name: 'Shield Statuses', cat: 'cpvp', on: true,
    desc: 'Shows when an enemy shield is disabled by an axe, and for how long.' },
  { slug: 'tiertagger', name: 'TierTagger', cat: 'cpvp', on: true,
    desc: 'Shows players\' PvP tiers (MCTiers) next to their name.' },
  { slug: 'shulkerboxtooltip', name: 'Shulker Box Tooltip', cat: 'cpvp', on: true,
    desc: 'Preview shulker contents on hover — restock faster.' },
  { slug: 'totem-pop-chams', name: 'Totem Pop Chams', cat: 'cpvp', on: false,
    desc: 'Draws a ghost of a player where they popped. XX Crystal already counts pops; enable for the visual.' },
  { slug: 'zoomify', name: 'Zoomify', cat: 'cpvp', on: false, desc: 'Smooth zoom key.' },

  // ---- performance
  { slug: 'sodium', name: 'Sodium', cat: 'fps', on: true, tag: 'HUGE FPS', desc: 'Modern renderer. 2–5× more FPS.' },
  { slug: 'sodium-extra', name: 'Sodium Extra', cat: 'fps', on: true, desc: 'Extra toggles: animations, particles, fog, FPS counter.' },
  { slug: 'reeses-sodium-options', name: "Reese's Sodium Options", cat: 'fps', on: true, desc: 'Cleaner video settings screen for Sodium.' },
  { slug: 'lithium', name: 'Lithium', cat: 'fps', on: true, desc: 'Faster game logic (physics, entities, ticking).' },
  { slug: 'ferrite-core', name: 'FerriteCore', cat: 'fps', on: true, desc: 'Cuts RAM use a lot — fewer lag spikes.' },
  { slug: 'immediatelyfast', name: 'ImmediatelyFast', cat: 'fps', on: true, desc: 'Faster HUD, text, entity and particle drawing.' },
  { slug: 'entityculling', name: 'Entity Culling', cat: 'fps', on: true, desc: 'Skips entities and chests you can\'t see.' },
  { slug: 'moreculling', name: 'More Culling', cat: 'fps', on: true, desc: 'Culls more block faces and item frames.' },
  { slug: 'modernfix', name: 'ModernFix', cat: 'fps', on: true, desc: 'Faster startup, less memory.' },
  { slug: 'krypton', name: 'Krypton', cat: 'fps', on: true, desc: 'Optimised network stack — smoother packets.' },
  { slug: 'badoptimizations', name: 'BadOptimizations', cat: 'fps', on: true, desc: 'Caches lightmap, sky and other per-frame work.' },
  { slug: 'scalablelux', name: 'ScalableLux', cat: 'fps', on: true, desc: 'Faster light engine: less stutter when blocks explode.' },
  { slug: 'dynamic-fps', name: 'Dynamic FPS', cat: 'fps', on: true, desc: 'Drops FPS when the game is in the background.' },
  { slug: 'exordium', name: 'Exordium', cat: 'fps', on: false, desc: 'Renders the HUD at a lower rate for more FPS (can look choppy).' },
  { slug: 'c2me-fabric', name: 'C2ME', cat: 'fps', on: false, desc: 'Multithreaded chunk loading — mostly helps singleplayer.' },
];

/* ------------------------------------------------------------ modrinth */
const versionCache = new Map();
async function latestVersion(slugOrId, gv = GAME_VERSION) {
  const key = `${gv}|${slugOrId}`;
  if (versionCache.has(key)) return versionCache.get(key);
  const q = `loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(`["${gv}"]`)}`;
  const list = await fetchJson(`${API}/project/${encodeURIComponent(slugOrId)}/version?${q}`, { headers: UA });
  // prefer releases, then betas, then alphas; Modrinth returns newest first
  const pick = list.find((v) => v.version_type === 'release') || list.find((v) => v.version_type === 'beta') || list[0] || null;
  versionCache.set(key, pick);
  return pick;
}

/** Resolve the enabled mods + their required dependencies to concrete files. */
async function resolve(enabledSlugs, emit = () => {}, gv = GAME_VERSION) {
  const files = new Map();   // project_id -> { project, name, file }
  const missing = [];
  const queue = enabledSlugs.map((s) => ({ ref: s, name: (CATALOG.find((m) => m.slug === s) || {}).name || s }));
  const seen = new Set();
  let n = 0;
  while (queue.length) {
    const batch = queue.splice(0, queue.length);
    await pool(batch, 6, async ({ ref, name }) => {
      if (seen.has(ref)) return;
      seen.add(ref);
      emit({ stage: 'mods', text: `Resolving ${name}`, done: ++n, total: n + queue.length });
      let v;
      try { v = await latestVersion(ref, gv); } catch (e) { v = null; }
      if (!v) { missing.push(name); return; }
      if (files.has(v.project_id)) return;
      seen.add(v.project_id);
      const file = v.files.find((f) => f.primary) || v.files[0];
      files.set(v.project_id, { project: v.project_id, name, version: v.version_number, file: { url: file.url, name: file.filename, sha1: file.hashes.sha1, size: file.size } });
      for (const d of v.dependencies || []) {
        if (d.dependency_type !== 'required' || !d.project_id) continue;
        if (!seen.has(d.project_id)) queue.push({ ref: d.project_id, name: `${name} dependency` });
      }
    });
  }
  return { files: [...files.values()], missing };
}

const sha1 = (buf) => crypto.createHash('sha1').update(buf).digest('hex');

/** Make <gameDir>/mods match the selection. Returns { installed, missing }. */
async function sync(opts, emit = () => {}) {
  const { root, gameDir, enabled, bundled } = opts;
  const gv = opts.gameVersion || GAME_VERSION;
  const cache = path.join(root, 'modcache');
  const modsDir = path.join(gameDir, 'mods');
  fs.mkdirSync(cache, { recursive: true });
  fs.mkdirSync(modsDir, { recursive: true });
  const slugs = CATALOG.filter((m) => m.lock || enabled.includes(m.slug)).map((m) => m.slug);

  let res;
  const lockFile = path.join(cache, `resolved-${gv}.json`);
  try {
    res = await resolve(slugs, emit, gv);
    fs.writeFileSync(lockFile, JSON.stringify({ slugs, ...res }));
  } catch (e) {
    // offline: reuse the last resolution if it covers the same selection
    const last = fs.existsSync(lockFile) ? JSON.parse(fs.readFileSync(lockFile, 'utf8')) : null;
    if (!last || last.slugs.join() !== slugs.join()) throw new Error(`Could not reach Modrinth (${e.message})`);
    res = last;
  }

  let done = 0;
  await pool(res.files, 4, async (f) => {
    const dst = path.join(cache, f.file.sha1 + '.jar');
    if (!(fs.existsSync(dst) && sha1(fs.readFileSync(dst)) === f.file.sha1)) {
      const buf = await fetchBuffer(f.file.url, { headers: UA });
      if (sha1(buf) !== f.file.sha1) throw new Error(`Checksum mismatch for ${f.file.name}`);
      fs.writeFileSync(dst, buf);
    }
    emit({ stage: 'mods', text: `Downloaded ${f.name}`, done: ++done, total: res.files.length });
  });

  // remove what we installed last time, then install the new set
  const manifest = path.join(modsDir, '.xx-crystal-managed.json');
  let prev = [];
  try { prev = JSON.parse(fs.readFileSync(manifest, 'utf8')); } catch { /* first run */ }
  for (const name of prev) fs.rmSync(path.join(modsDir, name), { force: true });
  const now = [];
  // your own mods: they win over a pack mod with the same id (lets you pick another version of e.g. Sodium)
  const mine = usermods.enabled(root);
  const mineIds = new Set(mine.flatMap((m) => m.ids));
  for (const f of res.files) {
    const name = f.file.name;
    if (mineIds.size) {
      const id = usermods.inspect(path.join(cache, f.file.sha1 + '.jar')).id;
      if (id && mineIds.has(id)) continue;
    }
    // a user-installed jar with the exact same name wins
    if (fs.existsSync(path.join(modsDir, name)) && !prev.includes(name)) continue;
    fs.copyFileSync(path.join(cache, f.file.sha1 + '.jar'), path.join(modsDir, name));
    now.push(name);
  }
  for (const m of mine) {
    if (fs.existsSync(path.join(modsDir, m.file)) && !prev.includes(m.file)) continue;
    fs.copyFileSync(m.src, path.join(modsDir, m.file));
    now.push(m.file);
  }
  usermods.writeOverrides(gameDir, mine.flatMap((m) => m.ids));
  if (bundled && fs.existsSync(bundled) && gv === '1.21.4') {
    const name = 'xx-crystal.jar';
    fs.copyFileSync(bundled, path.join(modsDir, name));
    now.push(name);
  }
  fs.writeFileSync(manifest, JSON.stringify(now));
  return { installed: res.files.map((f) => ({ name: f.name, file: f.file.name, version: f.version })), missing: res.missing };
}

/** Icon URLs for the Mods page (one request for the whole list). */
let iconCache = null;
async function icons() {
  if (iconCache) return iconCache;
  const ids = encodeURIComponent(JSON.stringify(CATALOG.map((m) => m.slug)));
  const list = await fetchJson(`${API}/projects?ids=${ids}`, { headers: UA });
  iconCache = {};
  for (const p of list) iconCache[p.slug] = p.icon_url || '';
  return iconCache;
}

/* ------------------------------------------------------------ Modrinth search / install for My Mods */
async function search(query, gv = GAME_VERSION) {
  const facets = encodeURIComponent(JSON.stringify([['project_type:mod'], ['categories:fabric'], [`versions:${gv}`]]));
  const r = await fetchJson(`${API}/search?query=${encodeURIComponent(query || '')}&limit=24&index=${query ? 'relevance' : 'downloads'}&facets=${facets}`, { headers: UA });
  return (r.hits || []).map((h) => ({ id: h.project_id, slug: h.slug, name: h.title, desc: h.description, icon: h.icon_url || '', downloads: h.downloads, author: h.author }));
}

/** Download a Modrinth mod (+ its required dependencies that you don't already have) into My Mods. */
async function install(root, projectId, gv = GAME_VERSION, emit = () => {}) {
  const have = new Set(usermods.load(root).map((m) => m.modrinth).filter(Boolean));
  const packSlugs = new Set(CATALOG.map((m) => m.slug));
  const queue = [projectId], done = new Set(), added = [], rejected = [];
  while (queue.length) {
    const ref = queue.shift();
    if (done.has(ref)) continue;
    done.add(ref);
    const v = await latestVersion(ref, gv);
    if (!v) { if (ref === projectId) throw new Error(`No Fabric build for ${gv}`); continue; }
    if (ref !== projectId && have.has(v.project_id)) continue;
    const f = v.files.find((x) => x.primary) || v.files[0];
    emit({ text: `Downloading ${f.filename}` });
    const buf = await fetchBuffer(f.url, { headers: UA });
    if (sha1(buf) !== f.hashes.sha1) throw new Error(`Checksum mismatch for ${f.filename}`);
    const res = usermods.addBuffer(root, f.filename, buf, { modrinth: v.project_id, dep: ref !== projectId });
    added.push(...res.added); rejected.push(...res.rejected);
    for (const d of v.dependencies || []) {
      if (d.dependency_type !== 'required' || !d.project_id || done.has(d.project_id)) continue;
      queue.push(d.project_id);
    }
  }
  // dependencies that the pack already ships are not needed twice
  if (packSlugs.size) {
    const list = usermods.load(root);
    const ids = await fetchJson(`${API}/projects?ids=${encodeURIComponent(JSON.stringify([...packSlugs]))}`, { headers: UA }).catch(() => []);
    const packIds = new Set(ids.map((p) => p.id));
    for (const m of list) if (m.dep && packIds.has(m.modrinth)) usermods.remove(root, m.file);
  }
  return { added, rejected };
}

module.exports = { CATALOG, GAME_VERSION, VERSIONS, resolve, sync, icons, search, install };
