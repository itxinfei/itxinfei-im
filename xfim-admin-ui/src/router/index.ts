import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import AdminLayout from '@/layouts/AdminLayout.vue'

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
      // 其余菜单统一走占位页，页面内展示对接的接口前缀
      { path: 'messages', name: 'messages', component: () => import('@/pages/Placeholder.vue'), meta: { title: '消息审计', group: 'IM 管理', key: 'messages' } },
      { path: 'ding', name: 'ding', component: () => import('@/pages/Placeholder.vue'), meta: { title: 'DING 管理', group: 'IM 管理', key: 'ding' } },
      { path: 'groups', name: 'groups', component: () => import('@/pages/Placeholder.vue'), meta: { title: '群组与公告', group: 'IM 管理', key: 'groups' } },
      { path: 'files', name: 'files', component: () => import('@/pages/Placeholder.vue'), meta: { title: '云盘与文件', group: 'IM 管理', key: 'files' } },
      { path: 'mail', name: 'mail', component: () => import('@/pages/Placeholder.vue'), meta: { title: '邮件服务', group: 'IM 管理', key: 'mail' } },
      { path: 'org', name: 'org', component: () => import('@/pages/Placeholder.vue'), meta: { title: '组织架构', group: '系统管理', key: 'org' } },
      { path: 'roles', name: 'roles', component: () => import('@/pages/Placeholder.vue'), meta: { title: '角色权限', group: '系统管理', key: 'roles' } },
      { path: 'online', name: 'online', component: () => import('@/pages/Placeholder.vue'), meta: { title: '在线用户', group: '监控中心', key: 'online' } },
      { path: 'logs', name: 'logs', component: () => import('@/pages/Placeholder.vue'), meta: { title: '操作日志', group: '监控中心', key: 'logs' } },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

export default router
