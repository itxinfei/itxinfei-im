const {
  app,
  BrowserWindow,
  Menu,
  ipcMain,
  dialog,
  Notification,
  Tray,
  protocol,
  net,
  shell,
  globalShortcut
} = require('electron');
const path = require('path');
const fs = require('fs');
const { pathToFileURL } = require('url');

// Electron 用 file:// 直接打开 Vite 产物时，<script type="module" crossorigin> 会被 CORS 拦成白屏。
// 因此注册自定义 app:// 协议，从 itxinfei-im-web/dist 提供资源。
protocol.registerSchemesAsPrivileged([
  { scheme: 'app', privileges: { standard: true, secure: true, supportFetchAPI: true, corsEnabled: true, stream: true } }
]);

// 开发时读同仓库 itxinfei-im-web/dist；打包后构建产物放在 resources/web
const DIST_DIR = app.isPackaged
  ? path.join(process.resourcesPath, 'web')
  : path.join(__dirname, '..', 'itxinfei-im-web', 'dist');
const ICON_PATH = path.join(__dirname, 'icon.png');
// 与 itxinfei-im-web/vite.config.ts 的 server.port 保持一致（strictPort:false，被占用时会漂移）
const DEV_SERVER = 'http://localhost:5173';

/** 后端地址：环境变量优先，其次 --api=http://host:port，默认本机 8080 */
function readApiTarget() {
  const fromArg = process.argv.find((a) => a.startsWith('--api='))?.slice('--api='.length);
  return (process.env.ITXINFEI_IM_API_URL || fromArg || 'http://localhost:8080').replace(/\/+$/, '');
}
const API_TARGET = readApiTarget();

/** 这些路径属于后端接口；其余 app:// 请求才读 dist 静态文件 */
function isApiPath(pathname) {
  return (
    pathname === '/api' ||
    pathname.startsWith('/api/') ||
    ['/login', '/logout', '/getInfo', '/captchaImage'].includes(pathname)
  );
}

/**
 * app:// 页面里的 fetch('/login') 会落到 app://itxinfei-im/login，找不到文件。
 * 这里把后端接口同源代理到 ITXINFEI_IM_API_URL，既修掉 404，也避免 app:// 跨域 CORS。
 */
async function proxyApi(request, url) {
  const target = API_TARGET + url.pathname + url.search;
  const headers = new Headers(request.headers);
  headers.delete('host');
  headers.delete('origin');
  headers.delete('referer');
  const init = { method: request.method, headers, redirect: 'manual' };
  if (request.method !== 'GET' && request.method !== 'HEAD' && request.body) {
    init.body = request.body;
    init.duplex = 'half';
  }
  try {
    return await net.fetch(target, init);
  } catch (e) {
    const message = e instanceof Error ? e.message : String(e);
    return new Response(`后端不可达：${API_TARGET}\n${message}`, {
      status: 502,
      headers: { 'content-type': 'text/plain; charset=utf-8' }
    });
  }
}

let mainWindow = null;
let tray = null;
let isQuitting = false;

const gotLock = app.requestSingleInstanceLock();
if (!gotLock) {
  app.quit();
} else {
  app.on('second-instance', () => {
    showWindow();
  });

  app.whenReady().then(() => {
    // Windows 通知/任务栏归组依赖 AppUserModelID，不设会显示成 electron.app.Electron
    if (process.platform === 'win32') app.setAppUserModelId('com.itxinfei.im');

    // app:// 协议：后端接口走代理，其余映射到 itxinfei-im-web/dist 静态文件
    protocol.handle('app', async (request) => {
      const url = new URL(request.url);
      if (isApiPath(url.pathname)) return proxyApi(request, url);
      const rel = url.pathname === '/' ? 'index.html' : url.pathname.replace(/^\/+/, '');
      let filePath;
      try {
        filePath = path.normalize(path.join(DIST_DIR, decodeURIComponent(rel)));
      } catch {
        return new Response('Bad Request', { status: 400 });
      }
      // 防目录穿越：只允许读 dist 内的资源（前缀比较挡不住 dist-evil 这类同前缀目录）
      const relative = path.relative(DIST_DIR, filePath);
      if (relative.startsWith('..') || path.isAbsolute(relative)) {
        return new Response('Forbidden', { status: 403 });
      }
      if (!fs.existsSync(filePath)) return new Response('Not Found', { status: 404 });
      return net.fetch(pathToFileURL(filePath).toString());
    });

    createWindow();
    createTray();
    createMenu();
    registerShortcuts();

    app.on('activate', () => {
      if (BrowserWindow.getAllWindows().length === 0) createWindow();
      else showWindow();
    });
  });
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 800,
    minWidth: 900,
    minHeight: 600,
    show: false,
    // 用原生窗框：Web 端没有自绘窗口控制，frameless 会导致拖不动、关不掉
    frame: true,
    autoHideMenuBar: true,
    backgroundColor: '#f7f8fa',
    icon: ICON_PATH,
    title: '心飞 IM',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false,
      // 窗口收进托盘后 WebSocket 仍要收消息并弹系统通知，关掉后台节流
      backgroundThrottling: false,
      // 让 preload 同步拿到后端地址，WebSocket 直连时用
      additionalArguments: [`--api-base=${API_TARGET}`]
    }
  });

  // 优先加载 Vue 工程：开发态走 Vite dev server，生产态走 app:// 协议读 dist
  const devUrl = process.argv.includes('--dev') ? DEV_SERVER : process.env.VITE_DEV_SERVER_URL;
  const distIndex = path.join(DIST_DIR, 'index.html');
  if (devUrl) {
    mainWindow.loadURL(devUrl);
  } else if (fs.existsSync(distIndex)) {
    mainWindow.loadURL('app://itxinfei-im/index.html#/chat');
  } else {
    // 兜底：Vue 尚未构建时仍可打开静态原型，避免壳打不开
    mainWindow.loadFile(path.join(__dirname, '..', 'prototype', 'index.html'));
  }

  mainWindow.once('ready-to-show', () => {
    mainWindow.show();
  });

  // 关闭窗口 = 收到托盘，不退出进程；退出只能走托盘菜单或 Ctrl+Q
  mainWindow.on('close', (event) => {
    if (!isQuitting) {
      event.preventDefault();
      mainWindow.hide();
    }
  });

  // 站外链接交给系统浏览器，不在应用内开新窗口
  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https?:\/\//i.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
}

function showWindow() {
  if (!mainWindow) {
    createWindow();
    return;
  }
  if (mainWindow.isMinimized()) mainWindow.restore();
  mainWindow.show();
  mainWindow.focus();
}

function hideWindow() {
  mainWindow?.hide();
}

function toggleWindow() {
  if (mainWindow?.isVisible() && mainWindow.isFocused()) hideWindow();
  else showWindow();
}

function quitApp() {
  isQuitting = true;
  app.quit();
}

function createTray() {
  try {
    tray = new Tray(ICON_PATH);
  } catch (e) {
    // 没有图标时跳过托盘，不影响主窗口使用
    console.warn('[electron] 托盘创建失败', e);
    return;
  }
  tray.setToolTip('心飞 IM');
  tray.setContextMenu(
    Menu.buildFromTemplate([
      { label: '打开心飞 IM', click: showWindow },
      { label: '隐藏到托盘', click: hideWindow },
      { type: 'separator' },
      { label: '退出', click: quitApp }
    ])
  );
  tray.on('click', showWindow);
  tray.on('double-click', showWindow);
}

function createMenu() {
  const isMac = process.platform === 'darwin';
  const template = [
    ...(isMac
      ? [{
          label: app.name,
          submenu: [
            { role: 'about' },
            { type: 'separator' },
            { role: 'hide' },
            { role: 'hideOthers' },
            { role: 'unhide' },
            { type: 'separator' },
            { label: '退出', accelerator: 'Cmd+Q', click: quitApp }
          ]
        }]
      : []),
    {
      label: '文件',
      submenu: [
        { label: '打开主窗口', accelerator: 'CmdOrCtrl+Shift+M', click: showWindow },
        { label: '隐藏到托盘', click: hideWindow },
        { type: 'separator' },
        { label: '退出', accelerator: 'CmdOrCtrl+Q', click: quitApp }
      ]
    },
    {
      label: '编辑',
      submenu: [
        { role: 'undo', label: '撤销' },
        { role: 'redo', label: '重做' },
        { type: 'separator' },
        { role: 'cut', label: '剪切' },
        { role: 'copy', label: '复制' },
        { role: 'paste', label: '粘贴' },
        { role: 'selectAll', label: '全选' }
      ]
    },
    {
      label: '视图',
      submenu: [
        { role: 'reload', label: '刷新', accelerator: 'F5' },
        { role: 'toggleDevTools', label: '开发者工具', accelerator: 'F12' },
        { type: 'separator' },
        { role: 'resetZoom', label: '实际大小' },
        { role: 'zoomIn', label: '放大' },
        { role: 'zoomOut', label: '缩小' },
        { type: 'separator' },
        { role: 'togglefullscreen', label: '全屏', accelerator: 'F11' }
      ]
    },
    {
      label: '帮助',
      submenu: [
        {
          label: '关于心飞 IM',
          click: () => {
            dialog.showMessageBox(mainWindow, {
              type: 'info',
              title: '关于心飞 IM',
              message: '心飞 IM 桌面端',
              detail: `版本 ${app.getVersion()}\nElectron ${process.versions.electron}\nChromium ${process.versions.chrome}`,
              buttons: ['知道了']
            });
          }
        }
      ]
    }
  ];
  Menu.setApplicationMenu(Menu.buildFromTemplate(template));
}

function registerShortcuts() {
  // 全局唤起/收起；被系统或其他软件占用时静默失败
  const ok = globalShortcut.register('CommandOrControl+Alt+X', toggleWindow);
  if (!ok) console.warn('[electron] 全局快捷键 CommandOrControl+Alt+X 注册失败');
}

app.on('before-quit', () => {
  isQuitting = true;
  globalShortcut.unregisterAll();
});

// 托盘常驻：窗口全关也不退出，交给托盘菜单/退出快捷键
app.on('window-all-closed', () => {});

ipcMain.handle('window-minimize', () => mainWindow?.minimize());
ipcMain.handle('window-maximize', () => {
  if (!mainWindow) return;
  if (mainWindow.isMaximized()) mainWindow.unmaximize();
  else mainWindow.maximize();
});
// 标题栏关闭按钮与系统关闭一致：收进托盘，不退出
ipcMain.handle('window-close', () => hideWindow());
ipcMain.handle('window-is-maximized', () => mainWindow?.isMaximized() || false);
// 设置页用的真实客户端信息，版本来自安装包而不是 Web 端硬编码
ipcMain.handle('app-info', () => ({
  version: app.getVersion(),
  electron: process.versions.electron,
  chrome: process.versions.chrome,
  platform: process.platform
}));
ipcMain.handle('show-notification', (e, { title, body, ...data }) => {
  if (!Notification.isSupported()) return;
  const payload = { title, body, ...data };
  const notification = new Notification({ title, body, icon: ICON_PATH });
  notification.on('click', () => {
    showWindow();
    mainWindow?.webContents.send('notification-click', payload);
  });
  notification.show();
});
ipcMain.handle('show-open-dialog', async () => {
  const result = await dialog.showOpenDialog(mainWindow, {
    properties: ['openFile', 'multiSelections'],
    filters: [
      { name: '文档', extensions: ['doc', 'docx', 'xlsx', 'pptx', 'pdf'] },
      { name: '图片', extensions: ['jpg', 'jpeg', 'png', 'gif', 'webp'] }
    ]
  });
  return result.filePaths;
});
ipcMain.handle('show-save-dialog', async (e, { defaultPath, filters }) => {
  const result = await dialog.showSaveDialog(mainWindow, { defaultPath, filters });
  return result.filePath;
});
ipcMain.on('window-message', (e, message) => {
  mainWindow?.webContents.send('window-message', message);
});
