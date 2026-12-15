/* Exposes a minimal, explicit API to the launcher UI as window.poisonNative. */
const { contextBridge, ipcRenderer, webUtils } = require('electron');

const sub = (ch) => (fn) => {
  const h = (_e, p) => fn(p);
  ipcRenderer.on(ch, h);
  return () => ipcRenderer.removeListener(ch, h);
};

contextBridge.exposeInMainWorld('poisonNative', {
  accounts: () => ipcRenderer.invoke('poison:accounts'),
  login: () => ipcRenderer.invoke('poison:login'),
  logout: (uuid) => ipcRenderer.invoke('poison:logout', uuid),
  selectAccount: (uuid) => ipcRenderer.invoke('poison:select', uuid),
  versions: () => ipcRenderer.invoke('poison:versions'),
  launch: (config) => ipcRenderer.invoke('poison:launch', config),
  openFolder: (which, version, loader) => ipcRenderer.invoke('poison:openFolder', which, version, loader),
  info: () => ipcRenderer.invoke('poison:info'),
  readConfig: (version) => ipcRenderer.invoke('poison:config:read', version),
  writeConfig: (version, changes) => ipcRenderer.invoke('poison:config:write', version, changes),
  music: {
    list: () => ipcRenderer.invoke('poison:music:list'),
    pick: () => ipcRenderer.invoke('poison:music:pick'),
    add: (files) => ipcRenderer.invoke('poison:music:add', files),
    readFile: (file) => ipcRenderer.invoke('poison:music:readFile', file),
    saveConverted: (original, wav) => ipcRenderer.invoke('poison:music:saveConverted', original, wav),
    lyrics: (file, original) => ipcRenderer.invoke('poison:music:lyrics', file, original),
    lrc: (file) => ipcRenderer.invoke('poison:music:lrc', file),
    remove: (file) => ipcRenderer.invoke('poison:music:remove', file),
  },
  store: {
    search: (q) => ipcRenderer.invoke('poison:store:search', q),
    download: (item) => ipcRenderer.invoke('poison:store:download', item),
    playlist: (link) => ipcRenderer.invoke('poison:store:playlist', link),
    match: (track) => ipcRenderer.invoke('poison:store:match', track),
    cleanup: (file) => ipcRenderer.invoke('poison:store:cleanup', file),
  },
  pathFor: (file) => { try { return webUtils.getPathForFile(file); } catch { return ''; } },
  onProgress: sub('poison:progress'),
  onLog: sub('poison:log'),
  onExit: sub('poison:exit'),
  window: (action) => ipcRenderer.send('poison:window', action),
  close: () => ipcRenderer.send('poison:window', 'close'),
});
