/* Minimal, explicit API for the launcher UI (window.xx). */
const { contextBridge, ipcRenderer, webUtils } = require('electron');
const sub = (ch) => (fn) => { const h = (_e, p) => fn(p); ipcRenderer.on(ch, h); return () => ipcRenderer.removeListener(ch, h); };
contextBridge.exposeInMainWorld('xx', {
  accounts: () => ipcRenderer.invoke('xx:accounts'),
  login: () => ipcRenderer.invoke('xx:login'),
  logout: (u) => ipcRenderer.invoke('xx:logout', u),
  select: (u) => ipcRenderer.invoke('xx:select', u),
  catalog: () => ipcRenderer.invoke('xx:catalog'),
  icons: () => ipcRenderer.invoke('xx:icons'),
  launch: (c) => ipcRenderer.invoke('xx:launch', c),
  openFolder: (w, gv) => ipcRenderer.invoke('xx:openFolder', w, gv),
  userMods: () => ipcRenderer.invoke('xx:userMods'),
  addModsDialog: () => ipcRenderer.invoke('xx:addModsDialog'),
  addModFiles: (files) => ipcRenderer.invoke('xx:addModFiles', files),
  pathFor: (file) => { try { return webUtils.getPathForFile(file); } catch { return file && file.path; } },
  setUserMod: (f, on) => ipcRenderer.invoke('xx:setUserMod', f, on),
  removeUserMod: (f) => ipcRenderer.invoke('xx:removeUserMod', f),
  searchMods: (q, gv) => ipcRenderer.invoke('xx:searchMods', q, gv),
  installMod: (id, gv) => ipcRenderer.invoke('xx:installMod', id, gv),
  openModConfig: (ids, gv) => ipcRenderer.invoke('xx:openModConfig', ids, gv),
  openUrl: (u) => ipcRenderer.invoke('xx:openUrl', u),
  info: () => ipcRenderer.invoke('xx:info'),
  onProgress: sub('xx:progress'),
  onLog: sub('xx:log'),
  onExit: sub('xx:exit'),
  window: (a) => ipcRenderer.send('xx:window', a),
});
