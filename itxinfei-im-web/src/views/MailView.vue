<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import DAvatar from '@/components/base/DAvatar.vue'
import DButton from '@/components/base/DButton.vue'
import DIcon from '@/components/base/DIcon.vue'
import DModal from '@/components/base/DModal.vue'
import { MAILS, type MailItem } from '@/mock/mail'
import { USE_MOCK, mailApi } from '@/api'

type Folder = 'inbox' | 'star' | 'sent' | 'draft' | 'trash'

const folder = ref<Folder>('inbox')
/** 邮件列表：真实模式初值为空，接口回来再填充；只有演示模式才用本地种子 */
const mails = ref<MailItem[]>(USE_MOCK ? [...MAILS] : [])
const mailsLoading = ref(false)
const mailsError = ref('')
/** 真实模式未加载完前不选中任何邮件，阅读区显示空态而不是第一封假邮件 */
const selectedId = ref('')
const keyword = ref('')

const FOLDERS: { key: Folder; label: string; icon: 'mail' | 'star' | 'arrowUp' | 'edit' | 'close' }[] = [
  { key: 'inbox', label: '收件箱', icon: 'mail' },
  { key: 'star', label: '星标邮件', icon: 'star' },
  { key: 'sent', label: '已发送', icon: 'arrowUp' },
  { key: 'draft', label: '草稿箱', icon: 'edit' },
  { key: 'trash', label: '垃圾箱', icon: 'close' },
]

function folderOf(f: Folder): MailItem[] {
  if (f === 'star') return mails.value.filter((m) => m.starred)
  return mails.value.filter((m) => m.folder === f)
}

const list = computed<MailItem[]>(() => {
  let l = folderOf(folder.value)
  const k = keyword.value.trim().toLowerCase()
  if (k) l = l.filter((m) => m.subject.toLowerCase().includes(k) || m.from.toLowerCase().includes(k))
  return l
})

const unreadCount = computed(() => mails.value.filter((m) => m.unread && m.folder === 'inbox').length)
const starCount = computed(() => mails.value.filter((m) => m.starred).length)

const selected = computed<MailItem | undefined>(() => mails.value.find((m) => m.id === selectedId.value))

function openMail(m: MailItem) {
  selectedId.value = m.id
  // 回复框跟着当前邮件走：否则在 A 邮件里写了一半，点开 B 会直接把 A 的内容发给 B
  reply.value = ''
  if (m.unread) {
    m.unread = false
    if (!USE_MOCK) mailApi.markRead(m.id).catch(() => undefined)
  }
}

/** 切文件夹：列表换了，右侧阅读区也必须跟着落到该文件夹第一封，不然会串邮件 */
function switchFolder(key: Folder): void {
  folder.value = key
  keyword.value = ''
  selectedId.value = folderOf(key)[0]?.id ?? ''
}

function markAllRead() {
  const unread = mails.value.filter((m) => m.unread)
  mails.value.forEach((m) => (m.unread = false))
  if (!USE_MOCK) unread.forEach((m) => mailApi.markRead(m.id).catch(() => undefined))
}

function toggleStar(m: MailItem) {
  m.starred = !m.starred
  if (!USE_MOCK) mailApi.star(m.id, m.starred).catch(() => undefined)
}

/** 删除 = 移入垃圾箱：本地立刻从当前文件夹消失，选中项落到同文件夹下一封 */
async function moveToTrash(m: MailItem): Promise<void> {
  if (!USE_MOCK) {
    try {
      await mailApi.trash(m.id)
    } catch {
      return
    }
  }
  m.folder = 'trash'
  if (selectedId.value === m.id) selectedId.value = folderOf(folder.value)[0]?.id ?? ''
}

/* ---------- 回复 ---------- */
const reply = ref('')
const replyEl = ref<HTMLTextAreaElement | null>(null)
const replies = ref<Record<string, string[]>>({})

/** 顶部「回复」按钮：把焦点落到回复框，不额外弹窗 */
function focusReply(): void {
  replyEl.value?.focus()
}

function sendReply() {
  const text = reply.value.trim()
  const id = selectedId.value
  if (!text || !id) return
  replies.value[id] = [...(replies.value[id] ?? []), text]
  reply.value = ''
  if (!USE_MOCK) mailApi.reply(id, text).catch(() => undefined)
}

/* ---------- 写邮件 ---------- */
const composeOpen = ref(false)
const compose = ref({ to: '', subject: '', body: '' })

async function sendCompose() {
  if (!compose.value.to.trim() || !compose.value.subject.trim()) return

  if (!USE_MOCK) {
    try {
      await mailApi.send({
        to: compose.value.to,
        subject: compose.value.subject,
        content: compose.value.body,
      })
      mails.value = await mailApi.page()
    } catch {
      return
    }
    composeOpen.value = false
    compose.value = { to: '', subject: '', body: '' }
    folder.value = 'sent'
    const sent = mails.value.find((m) => m.folder === 'sent')
    if (sent) selectedId.value = sent.id
    return
  }

  const id = `local-${mails.value.length + 20}`
  mails.value.unshift({
    id,
    from: '我',
    email: 'zhangsan@xinfei.com',
    to: compose.value.to,
    subject: compose.value.subject,
    summary: compose.value.body.slice(0, 40) || '（无正文）',
    body: compose.value.body ? compose.value.body.split('\n') : ['（无正文）'],
    time: '刚刚',
    unread: false,
    starred: false,
    folder: 'sent',
    attachments: [],
    ccs: [],
  })
  composeOpen.value = false
  compose.value = { to: '', subject: '', body: '' }
  folder.value = 'sent'
  selectedId.value = id
}

/** 转发：把原邮件正文带到写邮件弹窗，收件人留空由用户填 */
function forwardMail(m: MailItem): void {
  compose.value = {
    to: '',
    subject: `转发：${m.subject}`,
    body: `\n\n---------- 原始邮件 ----------\n发件人：${m.from} <${m.email}>\n时间：${m.time}\n\n${m.body.join('\n')}`,
  }
  composeOpen.value = true
}

const folderLabel = computed(() => FOLDERS.find((f) => f.key === folder.value)?.label ?? '收件箱')

/** 真实后端模式：拉邮件列表并选中第一封。失败保持空态 + 提示，不回落演示数据 */
async function loadPage(): Promise<void> {
  if (USE_MOCK) return
  mailsLoading.value = true
  mailsError.value = ''
  try {
    const list = await mailApi.page()
    mails.value = list
    selectedId.value = list[0]?.id ?? ''
  } catch {
    mails.value = []
    selectedId.value = ''
    mailsError.value = '邮件加载失败'
  } finally {
    mailsLoading.value = false
  }
}

onMounted(loadPage)
</script>

<template>
  <div class="mail">
    <aside class="l2-panel">
      <div class="l2-head">
        <h2>邮箱</h2>
        <DButton variant="primary" size="sm" @click="composeOpen = true">
          <DIcon name="edit" :size="14" />
          写邮件
        </DButton>
      </div>

      <div class="search">
        <DIcon name="search" :size="14" />
        <input v-model="keyword" type="text" placeholder="搜索主题、发件人" aria-label="搜索邮件" />
      </div>

      <div class="folders">
        <button
          v-for="f in FOLDERS"
          :key="f.key"
          class="folder-row"
          :class="{ active: folder === f.key }"
          type="button"
          @click="switchFolder(f.key)"
        >
          <DIcon :name="f.icon" :size="15" />
          <span class="folder-label">{{ f.label }}</span>
          <span v-if="f.key === 'inbox' && unreadCount" class="folder-count">{{ unreadCount }}</span>
          <span v-else-if="f.key === 'star' && starCount" class="folder-count muted">{{ starCount }}</span>
        </button>
      </div>

      <div class="l2-foot">
        <div class="quota-head">
          <span>{{ USE_MOCK ? '邮箱容量' : '邮件统计' }}</span>
          <span>{{ USE_MOCK ? '12.4 / 30 GB' : `共 ${mails.length} 封 · 未读 ${unreadCount} 封` }}</span>
        </div>
        <div v-if="USE_MOCK" class="quota-bar"><span /></div>
      </div>
    </aside>

    <!-- 列表 -->
    <section class="list-panel">
      <div class="list-head">
        <span class="list-title">{{ folderLabel }}</span>
        <span class="list-count">{{ list.length }} 封</span>
        <button class="icon-btn" type="button" title="全部标记已读" aria-label="全部标记已读" @click="markAllRead">
          <DIcon name="check" :size="15" />
        </button>
        <button class="icon-btn" type="button" title="清空搜索" aria-label="清空搜索" @click="keyword = ''">
          <DIcon name="close" :size="15" />
        </button>
      </div>

      <div class="mail-scroll">
        <button
          v-for="m in list"
          :key="m.id"
          class="mail-row"
          :class="{ active: selectedId === m.id, unread: m.unread }"
          type="button"
          @click="openMail(m)"
        >
          <span class="unread-dot" :class="{ on: m.unread }" />
          <span class="mail-main">
            <span class="row-top">
              <span class="from ellipsis">{{ m.from }}</span>
              <span class="time">{{ m.time }}</span>
            </span>
            <span class="subject ellipsis">{{ m.subject }}</span>
            <span class="summary ellipsis">{{ m.summary }}</span>
            <span v-if="m.attachments.length" class="att-hint">
              <DIcon name="file" :size="12" />
              {{ m.attachments.length }} 个附件
            </span>
          </span>
          <span v-if="m.starred" class="star-mark"><DIcon name="star" :size="12" /></span>
        </button>

        <p v-if="mailsLoading" class="list-empty">正在加载邮件…</p>
        <p v-else-if="mailsError" class="list-empty">{{ mailsError }}</p>
        <div v-else-if="!list.length" class="empty">
          <div class="empty-icon"><DIcon name="mail" :size="26" /></div>
          <p>这个文件夹是空的</p>
        </div>
      </div>
    </section>

    <!-- 阅读区 -->
    <section class="reader">
      <template v-if="selected">
        <div class="reader-head">
          <div class="rh-main">
            <h1>{{ selected.subject }}</h1>
            <div class="rh-meta">
              <DAvatar :name="selected.from" size="md" />
              <div class="rh-sender">
                <span class="sender-name">{{ selected.from }}</span>
                <span class="sender-mail">&lt;{{ selected.email }}&gt;</span>
              </div>
              <span class="rh-time">{{ selected.time }}</span>
            </div>
            <div class="rh-to">
              收件人：{{ selected.to || '（未填写）' }}
              <span v-if="selected.ccs.length"> · 抄送：{{ selected.ccs.join('、') }}</span>
            </div>
          </div>
          <div class="rh-actions">
            <button class="icon-btn" type="button" title="回复" aria-label="回复" @click="focusReply">
              <DIcon name="reply" :size="16" />
            </button>
            <button class="icon-btn" type="button" title="转发" aria-label="转发" @click="forwardMail(selected)">
              <DIcon name="forward" :size="16" />
            </button>
            <button
              class="icon-btn"
              :class="{ on: selected.starred }"
              type="button"
              :title="selected.starred ? '取消星标' : '星标'"
              aria-label="星标"
              @click="toggleStar(selected)"
            >
              <DIcon name="star" :size="16" />
            </button>
            <button class="icon-btn" type="button" title="删除" aria-label="删除" @click="moveToTrash(selected)">
              <DIcon name="close" :size="16" />
            </button>
          </div>
        </div>

        <div class="reader-body">
          <div class="body-text">
            <p v-for="(p, i) in selected.body" :key="i">{{ p }}</p>
          </div>

          <div v-if="selected.attachments.length" class="attachments">
            <div class="att-title">附件（{{ selected.attachments.length }}）</div>
            <div v-for="a in selected.attachments" :key="a.name" class="att-card" title="附件仅展示，下载能力待接入">
              <span class="att-icon"><DIcon name="file" :size="16" /></span>
              <span class="att-main">
                <span class="att-name ellipsis">{{ a.name }}</span>
                <span class="att-size">{{ a.size }}</span>
              </span>
            </div>
          </div>

          <div v-for="(r, i) in replies[selected.id] ?? []" :key="'r' + i" class="my-reply">
            <div class="mr-head"><DAvatar name="我" size="sm" /> <span>我 · 刚刚回复</span></div>
            <p>{{ r }}</p>
          </div>
        </div>

        <div class="reply-bar">
          <div class="reply-box">
            <textarea ref="replyEl" v-model="reply" rows="2" :placeholder="`回复给 ${selected.from}…`" aria-label="回复邮件" />
            <div class="reply-foot">
              <span class="reply-tip">Shift + Enter 换行</span>
              <DButton variant="primary" size="sm" :disabled="!reply.trim()" @click="sendReply">发送</DButton>
            </div>
          </div>
        </div>
      </template>

      <div v-else class="reader-empty">
        <div class="empty-icon"><DIcon name="mail" :size="30" /></div>
        <p>选择一封邮件开始阅读</p>
      </div>
    </section>

    <!-- 写邮件 -->
    <DModal v-model="composeOpen" title="写邮件" :width="640">
      <div class="compose">
        <div class="c-row"><span class="c-label">收件人</span><input v-model="compose.to" class="c-input" type="text" placeholder="姓名或邮箱地址" /></div>
        <div class="c-row"><span class="c-label">主题</span><input v-model="compose.subject" class="c-input" type="text" placeholder="邮件主题" /></div>
        <textarea v-model="compose.body" class="c-body" rows="10" placeholder="正文…" />
      </div>
      <template #footer>
        <DButton variant="secondary" @click="composeOpen = false">取消</DButton>
        <DButton variant="primary" :disabled="!compose.to.trim() || !compose.subject.trim()" @click="sendCompose">发送</DButton>
      </template>
    </DModal>
  </div>
</template>

<style scoped>
.mail {
  flex: 1;
  min-width: 0;
  display: flex;
  height: 100%;
  overflow: hidden;
  background: var(--dt-bg-body);
}

/* ---------- L2 ---------- */
.l2-panel {
  width: 240px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-panel);
  border-right: 1px solid var(--dt-border-light);
}

.l2-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--dt-space-4) var(--dt-space-3) var(--dt-space-2);
}

.l2-head h2 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
}
.search {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  height: var(--dt-control-h-sm);
  margin: 0 var(--dt-space-3) var(--dt-space-2);
  padding: 0 var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
  color: var(--dt-text-secondary);
}

.search:focus-within {
  border-color: var(--dt-brand);
  box-shadow: 0 0 0 2px var(--dt-brand-glow);
}

.search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: var(--dt-fs-xs);
}

.folders {
  flex: 1;
  overflow-y: auto;
  padding: 0 var(--dt-space-2);
}

.folder-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  width: 100%;
  height: 36px;
  padding: 0 var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
  text-align: left;
}

.folder-row svg {
  color: var(--dt-text-secondary);
  flex-shrink: 0;
}

.folder-row:hover {
  background: var(--dt-bg-hover);
}

.folder-row.active {
  background: var(--dt-bg-active);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
}

.folder-row.active svg {
  color: var(--dt-brand);
}

.folder-label {
  flex: 1;
}

.folder-count {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-danger);
  color: var(--dt-text-inverse);
  font-size: 11px;
  line-height: 18px;
  text-align: center;
}

.folder-count.muted {
  background: transparent;
  color: var(--dt-text-secondary);
}

.l2-foot {
  flex-shrink: 0;
  padding: var(--dt-space-3);
  border-top: 1px solid var(--dt-border-light);
}

.quota-head {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: var(--dt-text-secondary);
  margin-bottom: 6px;
}

.quota-bar {
  height: 4px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-border-light);
  overflow: hidden;
}

.quota-bar span {
  display: block;
  width: 41%;
  height: 100%;
  background: var(--dt-brand);
}

/* ---------- 列表 ---------- */
.list-panel {
  width: 340px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
  border-right: 1px solid var(--dt-border-light);
}

.list-head {
  height: var(--dt-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  padding: 0 var(--dt-space-3);
  border-bottom: 1px solid var(--dt-border-light);
}

.list-title {
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-semibold);
}

.list-count {
  font-size: 11px;
  color: var(--dt-text-secondary);
  margin-right: auto;
}

.icon-btn {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
}

.icon-btn:hover {
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.icon-btn.on {
  color: var(--dt-warning);
}

.mail-scroll {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-2);
}

.mail-row {
  display: flex;
  align-items: flex-start;
  gap: var(--dt-space-2);
  width: 100%;
  padding: var(--dt-space-2) var(--dt-space-3);
  border-radius: var(--dt-radius-lg);
  text-align: left;
  position: relative;
}

.mail-row:hover {
  background: var(--dt-bg-hover);
}

.mail-row.active {
  background: var(--dt-bg-active);
}

.unread-dot {
  width: 6px;
  height: 6px;
  border-radius: var(--dt-radius-full);
  margin-top: 7px;
  flex-shrink: 0;
  background: transparent;
}

.unread-dot.on {
  background: var(--dt-brand);
}

.mail-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.row-top {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
}

.from {
  flex: 1;
  min-width: 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
}

.mail-row.unread .from,
.mail-row.unread .subject {
  font-weight: var(--dt-fw-semibold);
}

.time {
  flex-shrink: 0;
  font-size: 11px;
  color: var(--dt-text-secondary);
  font-variant-numeric: tabular-nums;
}

.subject {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
}

.mail-row.unread .subject {
  color: var(--dt-text-primary);
}

.summary {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.att-hint {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  margin-top: 2px;
  font-size: 10px;
  color: var(--dt-text-tertiary);
}

.star-mark {
  position: absolute;
  right: var(--dt-space-3);
  bottom: var(--dt-space-2);
  color: var(--dt-warning);
}

/* ---------- 阅读区 ---------- */
.reader {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
}

.reader-head {
  flex-shrink: 0;
  display: flex;
  gap: var(--dt-space-4);
  padding: var(--dt-space-5) var(--dt-space-6) var(--dt-space-4);
  border-bottom: 1px solid var(--dt-border-light);
}

.rh-main {
  flex: 1;
  min-width: 0;
}

.rh-main h1 {
  font-size: var(--dt-fs-lg);
  font-weight: var(--dt-fw-semibold);
  line-height: var(--dt-lh-tight);
  color: var(--dt-text-primary);
}

.rh-meta {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  margin-top: var(--dt-space-3);
}

.rh-sender {
  display: flex;
  align-items: baseline;
  gap: 6px;
  min-width: 0;
}

.sender-name {
  flex-shrink: 0;
  white-space: nowrap;
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
}

.sender-mail {
  font-size: 11px;
  color: var(--dt-text-secondary);
  font-family: var(--dt-font-mono);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rh-time {
  margin-left: auto;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  font-variant-numeric: tabular-nums;
}

.rh-to {
  margin-top: var(--dt-space-2);
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.rh-actions {
  display: flex;
  gap: 2px;
  flex-shrink: 0;
}

.reader-body {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-5) var(--dt-space-6);
}

.body-text p {
  font-size: var(--dt-fs-base);
  line-height: var(--dt-lh-loose);
  color: var(--dt-text-regular);
  margin-bottom: var(--dt-space-3);
  white-space: pre-line;
}

.attachments {
  margin-top: var(--dt-space-5);
  padding-top: var(--dt-space-4);
  border-top: 1px dashed var(--dt-border-light);
}

.att-title {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  margin-bottom: var(--dt-space-2);
}

.att-card {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  /* 固定 320px 在窄阅读区会横向溢出，改为跟随容器、上限 320 */
  width: 100%;
  max-width: 320px;
  padding: var(--dt-space-2);
  margin-bottom: var(--dt-space-1);
  border-radius: var(--dt-radius-md);
  border: 1px solid var(--dt-border-light);
  background: var(--dt-bg-panel);
  text-align: left;
  color: var(--dt-text-secondary);
}

.att-icon {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border-radius: var(--dt-radius-sm);
  background: var(--dt-danger-light);
  color: var(--dt-danger);
  flex-shrink: 0;
}

.att-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.att-name {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-primary);
}

.att-size {
  font-size: 10px;
  color: var(--dt-text-secondary);
}

.my-reply {
  margin-top: var(--dt-space-4);
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-panel);
}

.mr-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: var(--dt-text-secondary);
  margin-bottom: 6px;
}

.my-reply p {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
  line-height: var(--dt-lh-normal);
}

.reply-bar {
  flex-shrink: 0;
  padding: var(--dt-space-3) var(--dt-space-6) var(--dt-space-4);
  border-top: 1px solid var(--dt-border-light);
}

.reply-box {
  border-radius: var(--dt-radius-lg);
  border: 1px solid var(--dt-border);
  background: var(--dt-bg-panel);
  padding: var(--dt-space-2) var(--dt-space-3);
}

.reply-box:focus-within {
  border-color: var(--dt-brand);
  background: var(--dt-bg-card);
  box-shadow: 0 0 0 2px var(--dt-brand-glow);
}

.reply-box textarea {
  width: 100%;
  border: none;
  outline: none;
  background: transparent;
  resize: none;
  font-size: var(--dt-fs-sm);
  line-height: var(--dt-lh-normal);
  color: var(--dt-text-primary);
}

.reply-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: var(--dt-space-1);
}

.reply-tip {
  font-size: 10px;
  color: var(--dt-text-tertiary);
}

.reader-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--dt-space-2);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
}

/* 加载 / 错误提示：真实模式拉接口期间占位，不显示演示数据 */
.list-empty {
  margin: 0;
  padding: var(--dt-space-5) 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
  text-align: center;
}

.empty {
  padding: var(--dt-space-8) 0;
  text-align: center;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
}

.empty-icon {
  display: grid;
  place-items: center;
  width: 64px;
  height: 64px;
  margin: 0 auto var(--dt-space-3);
  border-radius: var(--dt-radius-2xl);
  background: var(--dt-bg-panel);
  color: var(--dt-text-tertiary);
}

/* ---------- 写邮件 ---------- */
.compose {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-2);
}

.c-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  height: var(--dt-control-h);
  border-bottom: 1px solid var(--dt-border-light);
}

.c-label {
  width: 56px;
  flex-shrink: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.c-input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: var(--dt-fs-base);
}

.c-body {
  margin-top: var(--dt-space-2);
  padding: var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  border: 1px solid var(--dt-border);
  font-size: var(--dt-fs-base);
  line-height: var(--dt-lh-normal);
  resize: vertical;
  outline: none;
}

.c-body:focus {
  border-color: var(--dt-brand);
}

/* 窄窗：压缩左右两栏，把宽度留给阅读区 */
@media (max-width: 1180px) {
  .l2-panel {
    width: 208px;
  }
  .list-panel {
    width: 300px;
  }
}

/* 720–1023：邮箱是三栏，左栏 208 + 列表 300 后阅读区只剩 150px左右，
   附件卡片和正文必然溢出。隐藏文件夹栏（列表头仍可切换文件夹），
   把宽度全部留给列表 + 阅读区；1024 起恢复三栏。 */
@media (max-width: 1023px) {
  .l2-panel {
    display: none;
  }

  .reader-head {
    padding: var(--dt-space-4) var(--dt-space-4) var(--dt-space-3);
  }
}
</style>
