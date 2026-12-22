import { createApp } from 'vue'

import App from './App.vue'
import router from './router'
import { createPinia } from 'pinia'
import '@/styles/global.css'

/**
 * 说明：
 * - 视觉层（布局/气泡/卡片/开关）全部自研，保证与钉钉基线一致；
 * - Element Plus 仅按需引入（用到哪个组件再 import），避免首屏打进 1MB 全量包。
 */
const app = createApp(App)

app.use(router)
app.use(createPinia())

// Electron 壳：窗口有系统按钮覆盖层，页面右上角要留出安全区
if ((window as unknown as { electronAPI?: unknown }).electronAPI) {
  document.body.classList.add('is-electron')
}

app.mount('#app')
