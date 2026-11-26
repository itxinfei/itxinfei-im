import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'
import { USE_MOCK, authApi } from '@/api'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', bare: true },
  },
  {
    path: '/',
    redirect: '/chat',
  },
  {
    path: '/chat',
    name: 'chat',
    component: () => import('@/views/ChatView.vue'),
    meta: { title: '消息', nav: 'chat' },
  },
  {
    path: '/contacts',
    name: 'contacts',
    component: () => import('@/views/ContactsView.vue'),
    meta: { title: '通讯录', nav: 'contacts' },
  },
  {
    path: '/calendar',
    name: 'calendar',
    component: () => import('@/views/CalendarView.vue'),
    meta: { title: '日历', nav: 'calendar' },
  },
  {
    path: '/docs',
    name: 'docs',
    component: () => import('@/views/DocsView.vue'),
    meta: { title: '云文档', nav: 'docs' },
  },
  {
    path: '/workbench',
    name: 'workbench',
    component: () => import('@/views/WorkbenchView.vue'),
    meta: { title: '工作台', nav: 'workbench' },
  },
  {
    path: '/approval',
    name: 'approval',
    component: () => import('@/views/ApprovalView.vue'),
    meta: { title: '审批', nav: 'approval' },
  },
  {
    path: '/mail',
    name: 'mail',
    component: () => import('@/views/MailView.vue'),
    meta: { title: '邮箱', nav: 'mail' },
  },
  {
    path: '/settings',
    name: 'settings',
    component: () => import('@/views/SettingsView.vue'),
    meta: { title: '设置', nav: 'settings' },
  },
]

const router = createRouter({
  // hash 模式：Electron 用 file:// 加载 dist 时也能正常路由
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

/** 真实模式下没有 token 一律先去登录页；mock 模式不拦，方便直接演示 */
router.beforeEach((to) => {
  if (USE_MOCK || to.meta.bare) return true
  const logged = authApi.isLoggedIn()
  return logged ? true : { path: '/login' }
})

router.afterEach((to) => {
  const title = to.meta.title as string | undefined
  document.title = title ? `${title} · 心飞 IM` : '心飞 IM'
})

export default router
