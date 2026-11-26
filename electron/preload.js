const { contextBridge, ipcRenderer } = require('electron');

/** 包一层：返回取消订阅函数，避免页面卸载后监听器泄漏 */
function on(channel, callback) {
  const listener = (_event, payload) => callback(payload);
  ipcRenderer.on(channel, listener);
  return () => ipcRenderer.removeListener(channel, listener);
}

contextBridge.exposeInMainWorld('electronAPI', {
  // 窗口控制
  minimize: () => ipcRenderer.invoke('window-minimize'),
  maximize: () => ipcRenderer.invoke('window-maximize'),
  close: () => ipcRenderer.invoke('window-close'),
  isMaximized: () => ipcRenderer.invoke('window-is-maximized'),

  // 文件操作
  openFiles: () => ipcRenderer.invoke('show-open-dialog'),
  saveFile: (opts) => ipcRenderer.invoke('show-save-dialog', opts),

  // 系统通知；点击通知会唤起主窗口并触发 onNotificationClick
  notify: (title, body, data) => ipcRenderer.invoke('show-notification', { title, body, ...data }),
  onNotificationClick: (callback) => on('notification-click', callback),

  // 菜单/托盘转发的消息
  onMenu: (callback) => on('window-message', callback),

  platform: process.platform,
  // 设置页显示真实版本：主进程读 app.getVersion()，避免页面里硬编码
  appInfo: () => ipcRenderer.invoke('app-info'),
  // HTTP 走 app:// 同源代理，WebSocket 需要直连后端，页面据此拼 ws:// 地址
  apiBase: (process.argv.find((a) => a.startsWith('--api-base=')) || '').slice('--api-base='.length)
});

// contextIsolation 下 preload 的 window 与页面隔离，必须走 contextBridge 才能被页面读到
contextBridge.exposeInMainWorld('isElectron', true);
