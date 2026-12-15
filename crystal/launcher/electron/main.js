/* XX Crystal — Electron main process. */
const { app, BrowserWindow, ipcMain, shell, dialog } = require('electron');
const path = require('path');
const fs = require('fs');
const auth = require('./auth');
const game = require('./game');
const modpack = require('./modpack');
const options = require('./options');
const usermods = require('./usermods');

if (!app.requestSingleInstanceLock()) app.quit();

let win;
let running = null;

const gameRoot = () => path.join(app.getPath('appData'), '.xx-crystal');
const runtimeRoot = () => path.join(gameRoot(), 'runtime');
// our in-game mod ships inside the exe (extraResources) or build/mod when run from source
const modDir = () => (app.isPackaged ? path.join(process.resourcesPath, 'mod') : path.join(__dirname, '..', 'build', 'mod'));
/** The in-game client build for a Minecraft version (null where there is none). */
const CLIENT_JARS = { '1.21.4': 'xx-crystal.jar', '1.21.5': 'xx-crystal-1.21.5.jar' };
const bundledJar = (gv) => { const f = CLIENT_JARS[gv || modpack.GAME_VERSION]; return f ? path.join(modDir(), f) : null; };

function createWindow() {
  win = new BrowserWindow({
    width: 1240, height: 780, minWidth: 980, minHeight: 640,
    frame: false, backgroundColor: '#07060d', title: 'XX Crystal', show: false,
    icon: path.join(__dirname, '..', 'build', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: true },
  });
  win.once('ready-to-show', () => win.show());
  win.loadFile(path.join(__dirname, '..', 'app', 'index.html'));
  win.webContents.setWindowOpenHandler(({ url }) => { if (/^https:\/\//.test(url)) shell.openExternal(url); return { action: 'deny' }; });
}

const send = (ch, p) => { if (win && !win.isDestroyed()) win.webContents.send(ch, p); };

ipcMain.handle('xx:accounts', () => auth.publicView());
ipcMain.handle('xx:login', () => auth.login());
ipcMain.handle('xx:logout', (_e, uuid) => auth.logout(uuid));
ipcMain.handle('xx:select', (_e, uuid) => auth.select(uuid));
ipcMain.handle('xx:catalog', () => ({ mods: modpack.CATALOG, version: modpack.GAME_VERSION, versions: modpack.VERSIONS, presets: Object.keys(options.PRESETS) }));
ipcMain.handle('xx:icons', async () => { try { return await modpack.icons(); } catch { return {}; } });

ipcMain.handle('xx:launch', async (_e, cfg) => {
  if (running) return { ok: false, message: 'Minecraft is already running.' };
  try {
    send('xx:progress', { stage: 'auth', text: 'Signing in to Minecraft services', done: 0, total: 1 });
    const authorization = await auth.getLaunchAuth();
    running = { at: Date.now() };
    const gameDir = game.instanceDir(gameRoot(), cfg.gameVersion);
    if (cfg.videoPreset) options.applyPreset(gameDir, cfg.videoPreset);
    const res = await game.launch({
      ram: cfg.ram, jvm: cfg.jvm, jvmPreset: cfg.jvmPreset, width: cfg.width, height: cfg.height, fullscreen: cfg.fullscreen,
      root: gameRoot(), runtimeRoot: runtimeRoot(), auth: authorization,
      enabledMods: cfg.mods || [], bundledJar: bundledJar(cfg.gameVersion), gameVersion: cfg.gameVersion, clientConfig: cfg.client || null, server: cfg.server || null,
    }, (ev, p) => {
      if (ev === 'progress') send('xx:progress', p);
      else if (ev === 'log') send('xx:log', p);
      else if (ev === 'exit') { running = null; send('xx:exit', p); if (win && !win.isDestroyed() && !win.isVisible()) win.show(); }
    });
    if (cfg.closeOnLaunch && win) win.hide();
    return res;
  } catch (e) {
    running = null;
    return { ok: false, message: e && e.message ? e.message : String(e) };
  }
});

/* ---- My Mods */
const userList = () => {
  // jars dropped into any instance's mods folder by hand are picked up here
  const inst = path.join(gameRoot(), 'instances');
  if (!running && fs.existsSync(inst)) for (const d of fs.readdirSync(inst)) { try { usermods.adopt(gameRoot(), path.join(inst, d, 'mods')); } catch { /* skip */ } }
  const list = usermods.load(gameRoot());
  usermods.save(gameRoot(), list);
  return list;
};
ipcMain.handle('xx:userMods', () => userList());
ipcMain.handle('xx:addModsDialog', async () => {
  const r = await dialog.showOpenDialog(win, { title: 'Add mods', properties: ['openFile', 'multiSelections'], filters: [{ name: 'Fabric mods', extensions: ['jar'] }] });
  if (r.canceled || !r.filePaths.length) return { added: [], rejected: [], list: userList() };
  return { ...usermods.add(gameRoot(), r.filePaths), list: userList() };
});
ipcMain.handle('xx:addModFiles', (_e, files) => {
  const ok = (files || []).filter((f) => typeof f === 'string' && /\.jar$/i.test(f) && fs.existsSync(f));
  const bad = (files || []).filter((f) => !ok.includes(f)).map((f) => ({ name: path.basename(String(f)), reason: 'Only .jar mod files can be added.' }));
  const res = usermods.add(gameRoot(), ok);
  return { added: res.added, rejected: [...res.rejected, ...bad], list: userList() };
});
ipcMain.handle('xx:setUserMod', (_e, file, on) => usermods.setEnabled(gameRoot(), file, on));
ipcMain.handle('xx:removeUserMod', (_e, file) => usermods.remove(gameRoot(), file));
ipcMain.handle('xx:searchMods', async (_e, q, gv) => { try { return { ok: true, hits: await modpack.search(q, gv) }; } catch (e) { return { ok: false, message: e.message }; } });
ipcMain.handle('xx:installMod', async (_e, id, gv) => {
  try { const r = await modpack.install(gameRoot(), id, gv); return { ok: true, ...r, list: userList() }; }
  catch (e) { return { ok: false, message: e.message, list: userList() }; }
});
/** Open a mod's config file (matched by mod id) or the config folder. */
ipcMain.handle('xx:openModConfig', (_e, ids, gv) => {
  const cfgDir = path.join(game.instanceDir(gameRoot(), gv), 'config');
  fs.mkdirSync(cfgDir, { recursive: true });
  const norm = (s) => String(s).toLowerCase().replace(/[^a-z0-9]/g, '');
  const want = (ids || []).map(norm).filter((x) => x.length > 2);
  const hit = fs.readdirSync(cfgDir).find((f) => want.some((w) => norm(f).startsWith(w)));
  return shell.openPath(hit ? path.join(cfgDir, hit) : cfgDir);
});

ipcMain.handle('xx:openFolder', (_e, which, gv) => {
  const inst = game.instanceDir(gameRoot(), gv);
  if (which === 'usermods') { fs.mkdirSync(usermods.dir(gameRoot()), { recursive: true }); return shell.openPath(usermods.dir(gameRoot())); }
  const dir = { mods: path.join(inst, 'mods'), screenshots: path.join(inst, 'screenshots'), logs: path.join(inst, 'logs'), resourcepacks: path.join(inst, 'resourcepacks') }[which] || inst;
  fs.mkdirSync(dir, { recursive: true });
  return shell.openPath(dir);
});
ipcMain.handle('xx:info', () => ({ version: app.getVersion(), gameDir: gameRoot(), totalMem: Math.round(require('os').totalmem() / 1048576) }));
ipcMain.handle('xx:openUrl', (_e, url) => { if (/^https:\/\//.test(url)) shell.openExternal(url); });
ipcMain.on('xx:window', (_e, a) => {
  if (!win) return;
  if (a === 'min') win.minimize();
  else if (a === 'max') (win.isMaximized() ? win.unmaximize() : win.maximize());
  else if (a === 'close') win.close();
});

app.on('second-instance', () => { if (win) { if (win.isMinimized()) win.restore(); win.show(); win.focus(); } });
app.whenReady().then(() => { auth.load(); createWindow(); });
app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });
