import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import type { Component } from 'vue'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './styles/tokens.scss'
import './styles/element.scss'
import './styles/global.scss'

const app = createApp(App)

// 与 apartment-admin 同口径：全量引入 + 中文语言包 + 图标全局注册
for (const [key, component] of Object.entries(ElementPlusIconsVue) as [string, Component][]) {
  app.component(key, component)
}

app.use(ElementPlus, { locale: zhCn })
app.use(router)
app.mount('#app')
