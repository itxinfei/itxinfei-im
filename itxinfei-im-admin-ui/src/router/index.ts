import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import AdminLayout from '@/layouts/AdminLayout.vue'
import { getToken } from '@/api/http'

const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'login', component: () => import('@/pages/Login.vue'), meta: { title: '登录' } },
  {
    path: '/',
    component: AdminLayout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('@/pages/Dashboard.vue'), meta: { title: '概览', group: '工作台' } },
      {
        path: 'conversations',
        name: 'conversations',
        component: () => import('@/pages/Conversations.vue'),
        meta: { title: '会话管理', group: 'IM 管理' },
      },
      { path: 'users', name: 'users', component: () => import('@/pages/Users.vue'), meta: { title: '用户管理', group: '系统管理' } },
      { path: 'messages', name: 'messages', component: () => import('@/pages/Messages.vue'), meta: { title: '消息审计', group: 'IM 管理' } },
      { path: 'ding', name: 'ding', component: () => import('@/pages/Ding.vue'), meta: { title: 'DING 管理', group: 'IM 管理' } },
      { path: 'groups', name: 'groups', component: () => import('@/pages/Groups.vue'), meta: { title: '群组与公告', group: 'IM 管理' } },
      { path: 'files', name: 'files', component: () => import('@/pages/Files.vue'), meta: { title: '云盘与文件', group: 'IM 管理' } },
      { path: 'mail', name: 'mail', component: () => import('@/pages/Mail.vue'), meta: { title: '邮件服务', group: 'IM 管理' } },
      { path: 'org', name: 'org', component: () => import('@/pages/Org.vue'), meta: { title: '组织架构', group: '系统管理' } },
      { path: 'roles', name: 'roles', component: () => import('@/pages/Roles.vue'), meta: { title: '角色权限', group: '系统管理' } },
      {
        path: 'config',
        name: 'config',
        component: () => import('@/pages/SystemConfig.vue'),
        meta: { title: '系统配置', group: '系统管理' },
      },
      { path: 'online', name: 'online', component: () => import('@/pages/Online.vue'), meta: { title: '在线用户', group: '监控中心' } },
      { path: 'logs', name: 'logs', component: () => import('@/pages/Logs.vue'), meta: { title: '操作日志', group: '监控中心' } },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

/**
 * 登录态守卫：无 token 一律回登录页，并带上原目标便于登录后跳回。
 * 此前没有任何 beforeEach，未登录也能直接打开 /users /roles /config /logs。
 */
router.beforeEach((to) => {
  if (to.path === '/login') return true
  if (!getToken()) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router

