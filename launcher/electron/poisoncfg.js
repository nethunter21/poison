/*
 * Launcher <-> in-game config bridge.
 * The game keeps its state in <instance>/config/poison.json. The launcher writes changes to
 * <instance>/poison-config.json with a new "exported" stamp; the game applies them on its next
 * start (once per stamp). Reading merges both, so the launcher always shows what you'll get.
 */
const fs = require('fs');
const path = require('path');

const readJson = (p) => { try { return JSON.parse(fs.readFileSync(p, 'utf8')); } catch { return null; } };

function read(gameDir) {
  const game = readJson(path.join(gameDir, 'config', 'poison.json'));
  const pending = readJson(path.join(gameDir, 'poison-config.json'));
  const out = {};
  if (game && game.modules) {
    for (const [id, m] of Object.entries(game.modules)) out[id] = { on: m.on, key: m.key, s: { ...(m.settings || {}) } };
  }
  // launcher edits not imported by the game yet
  const notImported = pending && pending.exported && (!game || game.launcherStamp !== pending.exported);
  if (notImported && pending.modules) {
    for (const [id, m] of Object.entries(pending.modules)) {
      out[id] = out[id] || { s: {} };
      if (m.on !== undefined) out[id].on = m.on;
      if (m.s) Object.assign(out[id].s, m.s);
    }
  }
  return { modules: out, played: !!game, pending: !!notImported };
}

/** changes: { moduleId: { on?, s?: { settingId: value } } } */
function write(gameDir, changes) {
  fs.mkdirSync(gameDir, { recursive: true });
  const file = path.join(gameDir, 'poison-config.json');
  const game = readJson(path.join(gameDir, 'config', 'poison.json'));
  let pending = readJson(file);
  // already imported by the game -> start a fresh change set
  if (!pending || !pending.modules || (game && game.launcherStamp === pending.exported)) pending = { modules: {} };
  for (const [id, m] of Object.entries(changes || {})) {
    const cur = pending.modules[id] || (pending.modules[id] = {});
    if (m.on !== undefined) cur.on = m.on;
    if (m.s) cur.s = { ...(cur.s || {}), ...m.s };
  }
  pending.exported = new Date().toISOString();
  fs.writeFileSync(file, JSON.stringify(pending, null, 2));
  return read(gameDir);
}

module.exports = { read, write };
