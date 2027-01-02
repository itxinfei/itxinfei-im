import { createSSRApp } from 'vue'
import App from './App.vue'
import DemoBanner from './components/DemoBanner.vue'

export function createApp() {
  const app = createSSRApp(App)
  // 全局注册：各页根节点插一行 <DemoBanner /> 即可，避免每页重复 import
  app.component('DemoBanner', DemoBanner)
  return { app }
}
