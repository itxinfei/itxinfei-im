# 心飞 IM 桌面端壳

Electron 包着 `itxinfei-im-web` 的构建产物，负责窗口、托盘、系统通知和本地文件对话框。

## 开发运行

```powershell
# 1. 起桌面端 Web（mock 数据，端口 5210）
cd D:\MyCode\itxinfei-im\itxinfei-im-web
$env:VITE_USE_MOCK='true'; npm run dev -- --port 5210

# 2. 另开终端起壳
cd D:\MyCode\itxinfei-im\electron
npm install
npm run dev
```

`npm run dev` 会加载 `http://localhost:5210`。Vite 默认端口是 5173，所以必须显式指定 5210，和 `main.js` 里的 `DEV_SERVER` 对齐。

## 连真实后端运行

```powershell
cd D:\MyCode\itxinfei-im
npm --prefix itxinfei-im-web run build
cd electron
npm start
```

默认后端是 `http://localhost:8080`，换地址有两种方式：

```powershell
# 环境变量
$env:ITXINFEI_IM_API_URL='http://192.168.20.88:8080'; npm start

# 或命令行参数
npm start -- --api=http://192.168.20.88:8080
```

`app://` 页面里的 HTTP 请求由主进程同源代理到后端，不需要在后端配 CORS；WebSocket 走 `preload` 暴露的 `apiBase` 直连 `/ws/im`。

> 注意：`npm start` 读的是 `itxinfei-im-web/dist`，改完 Web 代码要先 `npm run build:web`，否则跑的还是旧产物。

## 打包 Windows 安装包

打包会先构建 `itxinfei-im-web`，再把产物放进 `resources/web`，不需要额外手工复制：

```powershell
cd D:\MyCode\itxinfei-im\electron
npm install

# 只生成未压缩目录，用于本地排查
npm run pack:dir

# 生成安装包 + 便携版（输出到 release/）
npm run dist:win
```

国内网络建议先设镜像，避免下载 Electron 和 NSIS 超时：

```powershell
$env:ELECTRON_MIRROR='https://npmmirror.com/mirrors/electron/'
$env:ELECTRON_BUILDER_BINARIES_MIRROR='https://npmmirror.com/mirrors/electron-builder-binaries/'
npm run dist:win
```

产物：

- `release/XinFeiIM-0.1.0-x64.exe`：NSIS 安装包，可选安装目录，创建桌面/开始菜单快捷方式。
- `release/XinFeiIM-0.1.0-portable.exe`：免安装便携版。
- `release/win-unpacked/`：解包目录，`pack:dir` 和 `dist:win` 都会生成一部分，方便直接运行 `心飞 IM.exe`。

安装包未做代码签名，Windows SmartScreen 可能提示「未知发布者」，内部分发选「仍要运行」即可。正式对外发布前需要补签名证书。

## 壳能力

- 原生窗框，最小 900×600；关闭窗口收进托盘，不退出进程。
- 托盘菜单：打开、隐藏、退出。
- 全局快捷键 `Ctrl+Alt+X` 唤起/收起；`Ctrl+Q` 退出。
- 系统通知点击后唤起主窗口并跳回对应会话；窗口收进托盘后仍保持 WebSocket 收消息。
- 菜单支持刷新（F5）、开发者工具（F12）、缩放、全屏。
- `preload` 通过 `contextBridge` 暴露 `window.electronAPI` 和 `window.isElectron`，页面不直接拿 Node 能力。

## 目录

```
electron/
├─ main.js       # 主进程：窗口、托盘、菜单、app:// 协议与 API 代理
├─ preload.js    # 渲染进程桥接
├─ icon.png      # 窗口/托盘图标
└─ package.json  # 仅壳自己的依赖
```
