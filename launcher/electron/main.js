/* XX Client — Electron main process. */
const { app, BrowserWindow, ipcMain, shell, dialog } = require('electron');
const path = require('path');
const fs = require('fs');
const auth = require('./auth');
const game = require('./game');
const library = require('./library');
const lyrics = require('./lyrics');
const poisoncfg = require('./poisoncfg');
const store = require('./store');

if (!app.requestSingleInstanceLock()) app.quit();

let win;
let running = null; // { startedAt }

const gameRoot = () => path.join(app.getPath('appData'), '.poison-client');
const runtimeRoot = () => path.join(gameRoot(), 'runtime');
const musicDir = () => path.join(gameRoot(), 'music');
// POISON mod + Fabric API shipped inside the exe (extraResources), or build/mods when run from source
const bundledModsDir = () => (app.isPackaged ? path.join(process.resourcesPath, 'mods') : path.join(__dirname, '..', 'build', 'mods'));

function createWindow() {
  win = new BrowserWindow({
    width: 1280, height: 800, minWidth: 1000, minHeight: 640,
    frame: false, backgroundColor: '#000000', title: 'XX Client', show: false,
    icon: path.join(__dirname, '..', 'build', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: true },
  });
  win.once('ready-to-show', () => win.show());
  win.loadFile(path.join(__dirname, '..', 'index.html'));
  // external links open in the real browser, never inside the launcher
  win.webContents.setWindowOpenHandler(({ url }) => { if (/^https:\/\//.test(url)) shell.openExternal(url); return { action: 'deny' }; });
}

const send = (ch, payload) => { if (win && !win.isDestroyed()) win.webContents.send(ch, payload); };

/* ---------- accounts ---------- */
ipcMain.handle('poison:accounts', () => auth.publicView());
ipcMain.handle('poison:login', () => auth.login());
ipcMain.handle('poison:logout', (_e, uuid) => auth.logout(uuid));
ipcMain.handle('poison:select', (_e, uuid) => auth.select(uuid));

/* ---------- versions ---------- */
ipcMain.handle('poison:versions', async () => {
  try { return { ok: true, ...(await game.listVersions()) }; } catch (e) { return { ok: false, message: e.message }; }
});

/* ---------- launch ---------- */
ipcMain.handle('poison:launch', async (_e, config) => {
  if (running) return { ok: false, message: 'Minecraft is already running.' };
  const L = config.launcher || {};
  try {
    send('poison:progress', { stage: 'auth', text: 'Signing in to Minecraft services', done: 0, total: 1 });
    const authorization = await auth.getLaunchAuth();
    running = { startedAt: Date.now() };
    const res = await game.launch({
      version: config.profile.version,
      loader: config.profile.loader,
      ram: L.ram, jvm: L.jvm, width: L.width, height: L.height, fullscreen: L.fullscreen, javaPath: L.javaPath,
      root: gameRoot(), runtimeRoot: runtimeRoot(), bundledModsDir: bundledModsDir(), auth: authorization,
      musicDir: musicDir(), server: config.server || null,
    }, (ev, payload) => {
      if (ev === 'progress') send('poison:progress', payload);
      else if (ev === 'log') send('poison:log', payload);
      else if (ev === 'exit') {
        running = null;
        send('poison:exit', payload);
        if (win && !win.isDestroyed() && !win.isVisible()) win.show();
      }
    });
    if (L.closeOnLaunch && win) win.hide(); // comes back when the game closes
    return res;
  } catch (e) {
    running = null;
    return { ok: false, message: e && e.message ? e.message : String(e) };
  }
});

/* ---------- in-game config (per version instance) ---------- */
const poisonDir = (version) => game.instanceDir(gameRoot(), version, 'Fabric');
ipcMain.handle('poison:config:read', (_e, version) => poisoncfg.read(poisonDir(version)));
ipcMain.handle('poison:config:write', (_e, version, changes) => poisoncfg.write(poisonDir(version), changes));

/* ---------- music library + automatic lyrics ---------- */
ipcMain.handle('poison:music:list', () => library.list(musicDir()));
ipcMain.handle('poison:music:pick', async () => {
  const r = await dialog.showOpenDialog(win, {
    title: 'Add songs', properties: ['openFile', 'multiSelections'],
    filters: [{ name: 'Audio', extensions: library.IMPORTABLE.map((e) => e.slice(1)) }],
  });
  return r.canceled ? [] : r.filePaths;
});
ipcMain.handle('poison:music:add', (_e, files) => library.add(musicDir(), (files || []).filter((f) => typeof f === 'string')));
ipcMain.handle('poison:music:readFile', (_e, file) => {
  if (!library.IMPORTABLE.includes(path.extname(file).toLowerCase())) throw new Error('not an audio file');
  return fs.readFileSync(file);
});
ipcMain.handle('poison:music:saveConverted', (_e, original, wav) => library.saveConverted(musicDir(), original, wav));
ipcMain.handle('poison:music:lyrics', async (_e, file, original) => {
  try {
    const meta = lyrics.readTags(original && fs.existsSync(original) ? original : file);
    return { ok: true, status: await lyrics.fetchFor(file, meta) };
  } catch (e) { return { ok: false, status: lyrics.status(file), message: e.message }; }
});
ipcMain.handle('poison:music:lrc', (_e, file) => { try { return fs.readFileSync(lyrics.lrcPath(file), 'utf8'); } catch { return ''; } });
ipcMain.handle('poison:music:remove', (_e, file) => { library.remove(musicDir(), file); return library.list(musicDir()); });

/* ---------- song search (free / Creative Commons sources) + playlist import ---------- */
ipcMain.handle('poison:store:search', async (_e, q) => { try { return await store.search(String(q || '')); } catch (e) { return { ok: false, results: [], message: e.message }; } });
ipcMain.handle('poison:store:download', async (_e, item) => {
  try { return { ok: true, file: await store.download(item, path.join(musicDir(), '.downloads')) }; } catch (e) { return { ok: false, message: e.message }; }
});
ipcMain.handle('poison:store:playlist', async (_e, link) => { try { return { ok: true, ...(await store.playlist(String(link || ''))) }; } catch (e) { return { ok: false, message: e.message }; } });
ipcMain.handle('poison:store:match', async (_e, track) => { try { return { ok: true, item: await store.match(track || {}) }; } catch (e) { return { ok: false, message: e.message }; } });
ipcMain.handle('poison:store:cleanup', (_e, file) => {
  const dl = path.resolve(musicDir(), '.downloads');
  if (file && path.dirname(path.resolve(file)) === dl) fs.rmSync(file, { force: true });
});

/* ---------- misc ---------- */
ipcMain.handle('poison:openFolder', (_e, which, version, loader) => {
  const inst = version ? game.instanceDir(gameRoot(), version, loader) : gameRoot();
  const dir = { mods: path.join(inst, 'mods'), screenshots: path.join(inst, 'screenshots'), music: musicDir() }[which] || inst;
  fs.mkdirSync(dir, { recursive: true });
  return shell.openPath(dir);
});
ipcMain.handle('poison:info', () => ({
  version: app.getVersion(), gameDir: gameRoot(), platform: process.platform,
  poisonFor: Object.keys(game.readModManifest(bundledModsDir())), // game versions with the in-game client
}));
ipcMain.on('poison:window', (_e, action) => {
  if (!win) return;
  if (action === 'min') win.minimize();
  else if (action === 'max') (win.isMaximized() ? win.unmaximize() : win.maximize());
  else if (action === 'close') win.close();
});

app.on('second-instance', () => { if (win) { if (win.isMinimized()) win.restore(); win.show(); win.focus(); } });
app.whenReady().then(() => { auth.load(); createWindow(); });
app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });
app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
