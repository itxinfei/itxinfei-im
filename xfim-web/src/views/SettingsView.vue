<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import DButton from '@/components/base/DButton.vue'
import DModal from '@/components/base/DModal.vue'
import DIcon from '@/components/base/DIcon.vue'
import { USE_MOCK, authApi } from '@/api'
import type { UserProfile } from '@/api/types'
import { notifyEnabled, setNotifyEnabled } from '@/realtime/desktopNotification'

interface AppInfo {
  version: string
  electron: string
  chrome: string
  platform: string
}

interface DesktopBridge {
  appInfo?: () => Promise<AppInfo>
}

const router = useRouter()
const profile = ref<UserProfile>({ userId: '', name: '', dept: '' })
const loading = ref(true)
const appInfo = ref<AppInfo | null>(null)
const logoutOpen = ref(false)

const isDesktop = computed(() => Boolean((window as Window & { isElectron?: boolean }).isElectron))
const initial = computed(() => profile.value.name.slice(0, 1) || '我')
const platformText = computed(() => {
  const p = appInfo.value?.platform
  if (p === 'win32') return 'Windows 桌面端'
  if (p === 'darwin') return 'macOS 桌面端'
  if (p) return `${p} 桌面端`
  return '浏览器'
})
const versionText = computed(() => (appInfo.value?.version ? `v${appInfo.value.version}` : 'Web 预览'))

function bridge(): DesktopBridge | undefined {
  return (window as Window & { electronAPI?: DesktopBridge }).electronAPI
}

onMounted(async () => {
  const [me, info] = await Promise.all([
    authApi.profile().catch(() => null),
    Promise.resolve(bridge()?.appInfo?.()).catch(() => null),
  ])
  if (me) profile.value = me
  appInfo.value = info ?? null
  loading.value = false
})

function toggleNotify(e: Event): void {
  setNotifyEnabled((e.target as HTMLInputElement).checked)
}

function doLogout(): void {
  authApi.logout()
  void router.replace('/login')
}
</script>

<template>
  <div class="settings">
    <header class="view-head">
      <div class="head-main">
        <h1>设置</h1>
        <span class="head-sub">账号、通知与客户端信息</span>
      </div>
    </header>

    <div class="settings-body">
      <section class="card">
        <div class="card-head">
          <h2>
            <DIcon name="users" :size="15" />
            账号资料
          </h2>
        </div>
        <div class="account">
          <span class="account-avatar">{{ initial }}</span>
          <div class="account-main">
            <span class="account-name">{{ loading ? '加载中…' : profile.name || '未命名用户' }}</span>
            <span class="account-sub">{{ profile.dept || '心飞科技' }}</span>
          </div>
          <span class="account-tag">{{ USE_MOCK ? '演示账号' : '已登录' }}</span>
        </div>
        <dl class="rows">
          <div class="row">
            <dt>账号</dt>
            <dd>{{ profile.userId || '—' }}</dd>
          </div>
          <div class="row">
            <dt>登录状态</dt>
            <dd>{{ USE_MOCK ? '本地演示，无需服务端' : '令牌已保存，接口自动鉴权' }}</dd>
          </div>
        </dl>
      </section>

      <section class="card">
        <div class="card-head">
          <h2>
            <DIcon name="bell" :size="15" />
            通知
          </h2>
        </div>
        <label class="switch-row">
          <span class="switch-main">
            <span class="switch-name">桌面通知</span>
            <span class="switch-sub">窗口失焦或收进托盘时，新消息和 DING 弹系统通知</span>
          </span>
          <input type="checkbox" :checked="notifyEnabled" @change="toggleNotify" />
        </label>
        <p class="card-note">
          {{ isDesktop ? '关闭后仅停止系统弹窗，应用内消息、未读角标和 DING 列表不受影响。' : '当前在浏览器中运行，系统通知只在桌面客户端生效；开关会保留，进入客户端后按此设置执行。' }}
        </p>
      </section>

      <section class="card">
        <div class="card-head">
          <h2>
            <DIcon name="grid" :size="15" />
            客户端
          </h2>
          <span class="head-tag">{{ versionText }}</span>
        </div>
        <dl class="rows">
          <div class="row">
            <dt>运行环境</dt>
            <dd>{{ platformText }}</dd>
          </div>
          <div v-if="isDesktop" class="row">
            <dt>Electron</dt>
            <dd>{{ appInfo?.electron || '—' }}</dd>
          </div>
          <div v-if="isDesktop" class="row">
            <dt>Chromium</dt>
            <dd>{{ appInfo?.chrome || '—' }}</dd>
          </div>
          <div class="row">
            <dt>全局快捷键</dt>
            <dd>
              <kbd>Ctrl</kbd>
              <span class="plus">+</span>
              <kbd>Alt</kbd>
              <span class="plus">+</span>
              <kbd>X</kbd>
              <span class="kbd-hint">唤起或收起窗口</span>
            </dd>
          </div>
        </dl>
        <p v-if="!isDesktop" class="card-note">桌面端专属能力（托盘常驻、系统通知、全局快捷键）需安装客户端后使用。</p>
      </section>

      <section class="card danger-card">
        <div class="card-head">
          <h2>退出登录</h2>
        </div>
        <div class="logout-row">
          <span class="switch-main">
            <span class="switch-name">退出当前账号</span>
            <span class="switch-sub">清空本地令牌，下次进入需要重新登录</span>
          </span>
          <DButton variant="secondary" @click="logoutOpen = true">退出登录</DButton>
        </div>
      </section>
    </div>

    <DModal v-model="logoutOpen" title="退出登录" :width="400">
      <p class="confirm-text">退出后将清空本地登录状态，未发送的草稿不会自动保存。确定退出吗？</p>
      <template #footer>
        <DButton variant="secondary" @click="logoutOpen = false">取消</DButton>
        <DButton variant="primary" @click="doLogout">退出</DButton>
      </template>
    </DModal>
  </div>
</template>

<style scoped>
.settings {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--dt-bg-body);
  overflow: hidden;
}

.view-head {
  height: var(--dt-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  padding: 0 var(--dt-space-5);
  border-bottom: 1px solid var(--dt-border-light);
  background: var(--dt-bg-card);
}

.head-main {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-3);
  min-width: 0;
}

.head-main h1 {
  font-size: var(--dt-fs-lg);
  font-weight: 600;
  color: var(--dt-text-primary);
}

.head-sub {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-tertiary);
}

.settings-body {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
  padding: var(--dt-space-4) var(--dt-space-5) var(--dt-space-6);
  max-width: 860px;
  width: 100%;
}

/* 宽屏下设置项单列会把右半屏整片留空：改成两列，账号/客户端在左，
   通知/退出在右，行序仍按 DOM 从左到右、从上到下，Tab 顺序不变。 */
@media (min-width: 1100px) {
  .head-main {
    width: 100%;
    max-width: 1080px;
    margin: 0 auto;
    padding-inline: var(--dt-space-5);
  }

  .settings-body {
    display: grid;
    grid-template-columns: minmax(0, 1.15fr) minmax(0, 0.85fr);
    align-content: start;
    align-items: start;
    max-width: 1080px;
    margin-inline: auto;
  }

  .settings-body > .card:nth-child(1) {
    grid-column: 1;
    grid-row: 1;
  }

  .settings-body > .card:nth-child(2) {
    grid-column: 2;
    grid-row: 1;
  }

  .settings-body > .card:nth-child(3) {
    grid-column: 1;
    grid-row: 2;
  }

  .settings-body > .danger-card {
    grid-column: 2;
    grid-row: 2;
    align-self: end;
  }
}

.card {
  padding: var(--dt-space-4);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-card);
}

.card-head {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  margin-bottom: var(--dt-space-3);
}

.card-head h2 {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  flex: 1;
  font-size: var(--dt-fs-md);
  font-weight: 600;
  color: var(--dt-text-primary);
}

.head-tag {
  padding: 2px var(--dt-space-2);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
}

.account {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-body);
}

.account-avatar {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-full);
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
  font-size: var(--dt-fs-lg);
  font-weight: 600;
}

.account-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.account-name {
  font-size: var(--dt-fs-md);
  font-weight: 600;
  color: var(--dt-text-primary);
}

.account-sub {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-tertiary);
}

.account-tag {
  padding: 2px var(--dt-space-2);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-success-light);
  color: var(--dt-success);
  font-size: var(--dt-fs-xs);
}

.rows {
  display: flex;
  flex-direction: column;
  margin-top: var(--dt-space-3);
}

.row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-4);
  padding: var(--dt-space-2) 0;
  border-bottom: 1px solid var(--dt-border-light);
  font-size: var(--dt-fs-sm);
}

.row:last-child {
  border-bottom: none;
}

.row dt {
  width: 96px;
  flex-shrink: 0;
  color: var(--dt-text-tertiary);
}

.row dd {
  min-width: 0;
  color: var(--dt-text-primary);
  word-break: break-all;
}

.switch-row,
.logout-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-4);
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-body);
}

.switch-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.switch-name {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
}

.switch-sub {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

.switch-row input {
  width: 40px;
  height: 22px;
  flex-shrink: 0;
  accent-color: var(--dt-brand);
}

.card-note {
  margin-top: var(--dt-space-2);
  font-size: var(--dt-fs-xs);
  line-height: 1.6;
  color: var(--dt-text-tertiary);
}

kbd {
  display: inline-block;
  min-width: 20px;
  padding: 1px 5px;
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-bg-body);
  color: var(--dt-text-primary);
  font-family: inherit;
  font-size: var(--dt-fs-xs);
  text-align: center;
}

.plus {
  margin: 0 2px;
  color: var(--dt-text-tertiary);
}

.kbd-hint {
  margin-left: var(--dt-space-2);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

.danger-card .card-head h2 {
  color: var(--dt-danger);
}

.confirm-text {
  font-size: var(--dt-fs-sm);
  line-height: 1.7;
  color: var(--dt-text-secondary);
}
</style>
