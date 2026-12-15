/* Writes competitive video settings into the instance's options.txt before launch. */
const fs = require('fs');
const path = require('path');

const PRESETS = {
  // max FPS, crisp: what most crystal players run
  competitive: { renderDistance: 8, simulationDistance: 6, maxFps: 260, enableVsync: false, graphicsMode: 0, renderClouds: '"false"', particles: 1,
    entityShadows: false, biomeBlendRadius: 0, fovEffectScale: 0.0, screenEffectScale: 0.0, entityDistanceScaling: 1.0, mipmapLevels: 2 },
  // weak laptops
  potato: { renderDistance: 5, simulationDistance: 5, maxFps: 260, enableVsync: false, graphicsMode: 0, renderClouds: '"false"', particles: 2,
    entityShadows: false, biomeBlendRadius: 0, fovEffectScale: 0.0, screenEffectScale: 0.0, entityDistanceScaling: 0.75, mipmapLevels: 0, ao: false },
  // nicer looking, still fast
  quality: { renderDistance: 12, simulationDistance: 8, maxFps: 260, enableVsync: false, graphicsMode: 1, renderClouds: '"fast"', particles: 0,
    entityShadows: true, biomeBlendRadius: 2, fovEffectScale: 0.0, screenEffectScale: 0.0, entityDistanceScaling: 1.0, mipmapLevels: 4 },
};

function applyPreset(gameDir, name) {
  const p = PRESETS[name];
  if (!p) return;
  const file = path.join(gameDir, 'options.txt');
  const lines = fs.existsSync(file) ? fs.readFileSync(file, 'utf8').split(/\r?\n/).filter(Boolean) : [];
  const map = new Map(lines.map((l) => { const i = l.indexOf(':'); return [l.slice(0, i), l.slice(i + 1)]; }));
  if (!map.has('version')) map.set('version', '4189'); // 1.21.4 data version, so the game doesn't upgrade-reset keys
  if (!map.has('onboardAccessibility')) map.set('onboardAccessibility', 'false');
  for (const [k, v] of Object.entries(p)) map.set(k, String(v));
  fs.mkdirSync(gameDir, { recursive: true });
  fs.writeFileSync(file, [...map].map(([k, v]) => `${k}:${v}`).join('\n') + '\n');
}

module.exports = { PRESETS, applyPreset };
