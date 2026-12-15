/* XX Crystal — Electron main process. */
const { app, BrowserWindow, ipcMain, shell } = require('electron');
const path = require('path');
const fs = require('fs');
const auth = require('./auth');
const game = require('./game');
const modpack = require('./modpack');
const options = require('./options');

if (!app.requestSingleInstanceLock()) app.quit();

let win;
let running = null;

const gameRoot = () => path.join(app.getPath('appData'), '.xx-crystal');
const runtimeRoot = () => path.join(gameRoot(), 'runtime');
// our in-game mod ships inside the exe (extraResources) or build/mod when run from source
const bundledJar = () => path.join(app.isPackaged ? path.join(process.resourcesPath, 'mod') : path.join(__dirname, '..', 'build', 'mod'), 'xx-crystal.jar');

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
ipcMain.handle('xx:catalog', () => ({ mods: modpack.CATALOG, version: modpack.GAME_VERSION, presets: Object.keys(options.PRESETS) }));
ipcMain.handle('xx:icons', async () => { try { return await modpack.icons(); } catch { return {}; } });

ipcMain.handle('xx:launch', async (_e, cfg) => {
  if (running) return { ok: false, message: 'Minecraft is already running.' };
  try {
    send('xx:progress', { stage: 'auth', text: 'Signing in to Minecraft services', done: 0, total: 1 });
    const authorization = await auth.getLaunchAuth();
    running = { at: Date.now() };
    const gameDir = game.instanceDir(gameRoot());
    if (cfg.videoPreset) options.applyPreset(gameDir, cfg.videoPreset);
    const res = await game.launch({
      ram: cfg.ram, jvm: cfg.jvm, jvmPreset: cfg.jvmPreset, width: cfg.width, height: cfg.height, fullscreen: cfg.fullscreen,
      root: gameRoot(), runtimeRoot: runtimeRoot(), auth: authorization,
      enabledMods: cfg.mods || [], bundledJar: bundledJar(), clientConfig: cfg.client || null, server: cfg.server || null,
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

ipcMain.handle('xx:openFolder', (_e, which) => {
  const inst = game.instanceDir(gameRoot());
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
