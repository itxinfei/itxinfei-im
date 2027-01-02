<template>
  <view class="xf-app chat" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <view class="nav">
      <view class="nav__back" @tap="back">
        <XIcon name="chevronLeft" :size="22" color="var(--t-1)" :stroke-width="2.2" />
      </view>
      <view class="nav__mid">
        <view class="nav__row">
          <text class="nav__title">{{ title }}</text>
          <text v-if="secretOn" class="nav__badge">密聊</text>
        </view>
        <text class="nav__sub" :class="{ 'nav__sub--online': !isGroupChat && isOnline }">{{ subtitle }}</text>
      </view>
      <view class="nav__acts">
        <view class="ibtn" @tap="openSecret">
          <XIcon name="lock" :size="19" :color="secretOn ? 'var(--c-brand)' : 'var(--t-1)'" />
        </view>
        <view class="ibtn" @tap="toSettings">
          <XIcon name="more" :size="19" color="var(--t-1)" />
        </view>
      </view>
    </view>

    <view v-if="secretOn" class="secretbar">
      <XIcon name="lock" :size="13" color="var(--c-brand)" />
      <text class="secretbar__txt">密聊已开启 · 新消息 60 秒后自动销毁</text>
    </view>

    <scroll-view
      scroll-y
      class="msgs"
      :show-scrollbar="false"
      :scroll-into-view="scrollTo"
      :scroll-with-animation="true"
    >
      <view class="tips">
        <text class="tips__txt">今天</text>
      </view>

      <view
        v-for="(m, i) in msgs"
        :key="m.id"
        :id="'m' + i"
        class="mrow"
        :class="{
          'mrow--mine': m.mine,
          'mrow--sys': m.type === 'system',
          'mrow--hit': String(m.id) === String(hitMsgId),
        }"
      >
        <view v-if="!m.mine && m.type !== 'system'" class="mrow__av" @tap="toProfile(m.name || '')">
          <XAvatar :name="m.name || ''" :src="m.avatar" :size="36" />
        </view>

        <view v-if="m.type === 'system'" class="sys">
          <text class="sys__txt">{{ m.text }}</text>
        </view>

        <view v-else class="mbody">
          <view v-if="!m.mine && m.name" class="mbody__srow">
            <text class="mbody__name">{{ m.name }}</text>
            <text class="mbody__stime">{{ m.time }}</text>
          </view>

          <view v-if="m.replyTo" class="quote">
            <text class="quote__author">{{ m.replyTo.author || '消息' }}</text>
            <text class="quote__txt">{{ m.replyTo.summary }}</text>
          </view>

          <view
            class="bubble"
            :class="{ 'bubble--mine': m.mine, 'bubble--image': m.type === 'image' }"
            @longpress="openActs(m, true)"
            @touchend="onBubbleTouchEnd"
            @contextmenu.prevent="openActs(m)"
          >
            <text v-if="m.type === 'text' || m.type === 'todo'" class="bubble__txt" :class="{ 'bubble__txt--mine': m.mine }">
              <text v-if="m.type === 'todo'" class="bubble__tag" :class="{ 'bubble__tag--mine': m.mine }">待办</text>{{ m.text }}
            </text>

            <view v-else-if="m.type === 'image'" class="imgmsg" @tap="openViewer(m)">
              <image
                v-if="m.image"
                class="imgmsg__img"
                :src="m.image"
                mode="aspectFill"
              />
              <view v-else class="imgmsg__ph">
                <XIcon name="image" :size="26" color="var(--t-3)" />
              </view>
              <view v-if="m.uploading" class="imgmsg__mask" @tap.stop="cancelUpload(m)">
                <text class="imgmsg__prog">上传中 {{ m.progress ?? 0 }}%</text>
                <text class="imgmsg__cancel-txt">取消</text>
              </view>
              <view v-else-if="m.failed" class="imgmsg__mask" @tap.stop="retryUpload(m)">
                <text class="imgmsg__prog">发送失败</text>
                <text class="imgmsg__cancel-txt">重试</text>
              </view>
              <text v-if="m.text" class="imgmsg__cap">{{ m.text }}</text>
            </view>

            <view v-else-if="m.type === 'file'" class="filemsg">
              <view class="filemsg__ico">
                <XIcon name="file" :size="20" color="var(--c-brand)" />
              </view>
              <view class="filemsg__info">
                <text class="filemsg__name">{{ m.fileName }}</text>
                <text class="filemsg__size" :class="{ 'filemsg__size--fail': m.failed }">
                  {{ m.uploading ? `上传中 ${m.progress ?? 0}%` : m.failed ? '发送失败' : m.fileSize }}
                </text>
              </view>
              <view v-if="m.uploading" class="filemsg__cancel" @tap.stop="cancelUpload(m)">
                <text class="filemsg__cancel-txt">取消</text>
              </view>
              <view v-else-if="m.failed" class="filemsg__cancel" @tap.stop="retryUpload(m)">
                <text class="filemsg__cancel-txt">重试</text>
              </view>
              <XIcon v-else name="download" :size="18" color="var(--t-3)" />
            </view>
          </view>

          <view v-if="m.mine" class="mbody__meta">
            <text v-if="m.secret" class="mbody__secret">密聊</text>
            <text class="mbody__time">{{ m.time }}</text>
            <text v-if="m.readCount" class="mbody__read">
              {{ m.readCount === '未读' ? '未读' : `已读 ${m.readCount}` }}
            </text>
          </view>
        </view>

        <view v-if="m.mine" class="mrow__av-self" @tap="toProfile(me.name)">
          <XAvatar :name="me.avatar || me.name" :size="36" />
        </view>
      </view>

      <view id="mEnd" class="msgs__end" />
    </scroll-view>

    <view v-if="plusOpen" class="plus">
      <view
        v-for="p in plusItems"
        :key="p.label"
        class="plus__item"
        @tap="plusTap(p.label)"
      >
        <view class="plus__ico">
          <XIcon :name="p.icon" :size="22" :color="p.color" />
        </view>
        <text class="plus__label">{{ p.label }}</text>
      </view>
    </view>

    <view v-if="emojiOpen" class="emoji">
      <view v-for="e in EMOJIS" :key="e" class="emoji__item" @tap="pickEmoji(e)">{{ e }}</view>
    </view>

    <view v-if="actMsg" class="acts" @tap="closeActs">
      <view class="acts__card" @tap.stop>
        <view class="acts__item" @tap="actReply">
          <text class="acts__txt">回复</text>
        </view>
        <view class="acts__item" @tap="actCopy">
          <text class="acts__txt">复制</text>
        </view>
        <view class="acts__item" @tap="actForward">
          <text class="acts__txt">转发</text>
        </view>
        <view v-if="actMsg.mine" class="acts__item" @tap="actRecall">
          <text class="acts__txt">撤回</text>
        </view>
        <view class="acts__item acts__item--danger" @tap="actDelete">
          <text class="acts__txt acts__txt--danger">删除</text>
        </view>
      </view>
      <view class="acts__cancel" @tap="closeActs">
        <text class="acts__txt">取消</text>
      </view>
    </view>

    <view v-if="viewer" class="viewer" @tap="viewer = null">
      <image
        v-if="viewer.image"
        class="viewer__img"
        :src="viewer.image"
        mode="aspectFit"
      />
      <view v-else class="viewer__ph">
        <XIcon name="image" :size="40" color="#ffffff" />
      </view>
      <text class="viewer__cap">{{ viewer.text }}</text>
      <view class="viewer__close">
        <XIcon name="close" :size="20" color="#ffffff" />
      </view>
    </view>

    <XSheet :visible="secretOpen" title="密聊模式" @close="secretOpen = false">
      <view class="sc">
        <view class="sc__head">
          <view class="sc__ico">
            <XIcon name="lock" :size="26" color="#ffffff" />
          </view>
          <view class="sc__info">
            <text class="sc__ttl">一对一加密会话</text>
            <text class="sc__cur">{{ secretOn ? '当前已开启' : '当前未开启' }}</text>
          </view>
        </view>

        <view v-for="it in SECRET_TIPS" :key="it" class="sc__tip">
          <XIcon name="checkCircle" :size="14" color="var(--c-success)" />
          <text class="sc__tip-txt">{{ it }}</text>
        </view>

        <view class="sc__btn" :class="{ 'sc__btn--off': secretOn }" @tap="toggleSecret">
          <text class="sc__btn-txt">{{ secretOn ? '关闭密聊' : '开启密聊' }}</text>
        </view>
      </view>
    </XSheet>

    <XSheet :visible="forwardOpen" title="转发给" @close="closeForward">
      <view class="fwd">
        <view class="fwd__search">
          <XIcon name="search" :size="16" color="var(--t-3)" />
          <input v-model="fq" class="fwd__input" placeholder="搜索会话" placeholder-class="fwd__ph" />
        </view>

        <scroll-view
          scroll-y
          class="fwd__list"
          :style="{ height: fwdListH + 'rpx' }"
          :show-scrollbar="false"
        >
          <view v-for="s in fwdList" :key="s.id" class="fwd__row" @tap="toggleTo(s.id)">
            <XAvatar :name="s.avatar" :size="34" :group="s.group" />
            <text class="fwd__name">{{ s.name }}</text>
            <view class="fwd__box" :class="{ 'fwd__box--on': forwardTo.includes(s.id) }">
              <XIcon v-if="forwardTo.includes(s.id)" name="check" :size="13" color="#ffffff" />
            </view>
          </view>
          <view v-if="!fwdList.length" class="fwd__empty">
            <text class="fwd__empty-txt">没有匹配的会话</text>
          </view>
        </scroll-view>

        <view v-if="forwardTo.length" class="fwd__chosen">
          <text class="fwd__chosen-txt">已选：{{ chosenNames }}</text>
        </view>

        <view class="fwd__btn" :class="{ 'fwd__btn--off': !forwardTo.length }" @tap="doForward">
          <text class="fwd__btn-txt">
            发送{{ forwardTo.length ? `（${forwardTo.length}）` : '' }}
          </text>
        </view>
      </view>
    </XSheet>

    <view v-if="mentionOpen" class="mention">
      <scroll-view scroll-y class="mention__list" :style="{ height: mentionH + 'rpx' }" :show-scrollbar="false">
        <view v-if="!mentionList.length" class="mention__empty">
          <text class="mention__empty-txt">没有匹配的成员</text>
        </view>
        <view v-for="u in mentionList" :key="u.userId" class="mention__row" @tap="pickMention(u)">
          <XAvatar :name="u.name" :src="u.avatar" :size="30" />
          <text class="mention__name">{{ u.name }}</text>
        </view>
      </scroll-view>
      <view class="mention__foot">
        <text class="mention__foot-txt">点成员插入 @昵称，可继续输入</text>
      </view>
    </view>

    <view class="composer-wrap">
      <view v-if="replyTo" class="replybar">
        <view class="replybar__body">
          <text class="replybar__name">回复 {{ replyTo.name || '消息' }}：</text>
          <text class="replybar__txt">{{ replySummary }}</text>
        </view>
        <view class="replybar__close" @tap="replyTo = null">
          <XIcon name="close" :size="14" color="var(--t-3)" />
        </view>
      </view>

      <view class="composer">
      <view class="composer__plus" @tap="togglePlus">
        <XIcon :name="plusOpen ? 'close' : 'plus'" :size="20" color="var(--t-1)" :stroke-width="2" />
      </view>
      <view class="composer__field">
        <textarea
          v-model="draft"
          class="composer__input"
          :auto-height="true"
          :maxlength="5000"
          :placeholder="secretOn ? '密聊消息，60 秒后销毁' : '输入消息…'"
          placeholder-class="composer__ph"          confirm-type="send"
          :show-confirm-bar="false"
          @input="onComposerInput"
          @confirm="send"
        />
        <view class="composer__emoji" @tap="toggleEmoji">
          <XIcon name="smile" :size="20" color="var(--t-2)" />
        </view>
      </view>
      <view class="composer__send" :class="{ 'composer__send--on': draft.trim() }" @tap="send">
        <text class="composer__send-txt">发送</text>
      </view>

      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showToast } from '@/ui/feedback'
import { computed, nextTick, ref, watch } from 'vue'
import { isDark } from '@/store/theme'
import { onLoad } from '@dcloudio/uni-app'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XSheet from '@/components/XSheet.vue'
import { type Msg } from '@/api/types'
import { fileApi, messageApi, mentionApi, UploadCanceledError, type MentionUser } from '@/api'
import { markRead, saveDraft, sessions, touchSession } from '@/store/im'
import { me } from '@/store/me'

const currentId = ref(0)
const replySummary = computed(() => {
  const m = replyTo.value
  if (!m) return ''
  return m.text || (m.type === 'file' ? `[文件] ${m.fileName ?? ''}` : `[${m.type}]`)
})
/* 标题从响应式会话表读，群改名后返回聊天页立刻能看到新名字 */
const title = computed(
  () => sessions.find((x) => x.id === currentId.value)?.name ?? '未命名会话',
)
const msgs = ref<Msg[]>([])
/** 从全局搜索跳进来时要定位的消息 id，定位后短暂描边提示 */
const hitMsgId = ref<string | number | null>(null)
const draft = ref('')
const plusOpen = ref(false)
const emojiOpen = ref(false)
const actMsg = ref<Msg | null>(null)
/** 长按打开时手指还没抬起，松手 tap 可能直接命中第一条动作；松手后 700ms 内不响应动作 */
const actsReady = ref(true)
/** 长按打开时手指还没抬起，松手 tap 会误触遮罩关闭；touchend 后留 400ms 防误触窗口 */
let ignoreCloseUntil = 0
let longPressAct = false
const viewer = ref<Msg | null>(null)
/** 本地气泡 id → 中止函数；只在这条消息还没上传完时存在 */
const uploadTasks = new Map<number, () => void>()
/** 失败后可重试的本地文件信息；发送成功即清掉，避免把 File 一直挂在页面 */
interface PendingUpload {
  convId: number
  type: 'image' | 'file'
  path: string
  name: string
  size: number
  file?: File
  quote?: Msg['replyTo']
}
const pendingUploads = new Map<number, PendingUpload>()
/** 引用回复：和桌面 Composer 的 replyBar 同义，只引用已落库 id */
const replyTo = ref<Msg | null>(null)
const scrollTo = ref('')
const secretOpen = ref(false)
const secretOn = ref(false)
const forwardOpen = ref(false)
const forwardTo = ref<number[]>([])
const fq = ref('')

/* @ 成员：和桌面端同一个后端接口，群里才能选；单聊不展示“提及”入口 */
const mentionUsers = ref<MentionUser[]>([])
const mentionOpen = ref(false)
const mentionQuery = ref('')
const mentionAt = ref(-1)
const mentionCaret = ref(0)
const selectedMentions = ref<MentionUser[]>([])
const mentionList = computed(() => {
  const k = mentionQuery.value.trim().toLowerCase()
  return mentionUsers.value
    .filter((u) => (k ? u.name.toLowerCase().includes(k) : true))
    .slice(0, 8)
})
/** 列表最多露出 5 行；命中一两个人时不铺一大片空白 */
const mentionH = computed(() => (mentionList.value.length ? Math.min(mentionList.value.length * 88, 440) : 120))

/* 会话选择器：转发给自己所在的会话没有意义，先排掉；搜索按名字过滤 */
const fwdList = computed(() => {
  const base = sessions.filter((s) => s.id !== currentId.value)
  const k = fq.value.trim()
  if (!k) return base
  return base.filter((s) => s.name.includes(k))
})

const SECRET_TIPS = ['消息仅在当前两台设备间加密传输', '发出后 60 秒自动销毁，不落云端', '对方截屏会在本会话内提示']

/** 单聊的副标题是「在线」，用绿色表达；群聊只报真实成员数，拿不到就写「群聊」，不编 8 人 3 人在线 */
const isGroupChat = computed(() => !!sessions.find((x) => x.id === currentId.value)?.group)
const subtitle = computed(() => {
  const s = sessions.find((x) => x.id === currentId.value)
  if (!s) return ''
  if (!s.group) return s.online ? '在线' : '离线'
  const count = s.memberCount || mentionUsers.value.length
  return count ? `${count} 人` : '群聊'
})
const isOnline = computed(() => !!sessions.find((x) => x.id === currentId.value)?.online)

const EMOJIS = [
  '😀', '😄', '😁', '😆', '😅', '😂', '🙂', '😊', '😇',
  '🥰', '😍', '🤩', '😘', '😗', '😚', '😋', '😜', '🤪',
  '🤗', '🤔', '🤨', '😐', '😑', '😶', '🙄', '😏', '😣',
  '😥', '😮', '🤐', '😯', '😪', '😫', '🥱', '😴', '😌',
  '🤓', '😎', '🤯', '😳', '🥺', '😢', '😭', '😤', '😠',
]

/* 四个入口都已接真实选择器：相册/拍摄选图，文件选本地文件，提及开成员面板 */
const plusItems = [
  { label: '相册', icon: 'image', color: 'var(--c-brand)' },
  { label: '拍摄', icon: 'camera', color: 'var(--c-brand)' },
  { label: '文件', icon: 'attach', color: 'var(--c-cyan)' },
  { label: '提及', icon: 'user', color: 'var(--c-brand)' },
]

onLoad((q) => {
  const id = Number(q?.id ?? 0)
  currentId.value = id
  hitMsgId.value = q?.mid ? String(q.mid) : null
  markRead(id)
  const s = sessions.find((x) => x.id === id)
  // 切回会话先把没发出去的草稿接上，和桌面端 draftText 同义
  draft.value = s?.draftText ?? ''
  void loadMessages()
  // 命中消息时由 loadMessages 定位，不再无条件贴底，否则刚滚到的那条又被拉回末尾
  if (!hitMsgId.value) {
    scrollToEnd(80)
    setTimeout(() => scrollToEnd(0), 320)
  }
})

/** 成员列表不阻塞消息加载；失败就退化成普通 @ 字符，不挡发送 */
async function loadMentionUsers(id: number) {
  try {
    const list = await mentionApi.users(id)
    if (id === currentId.value) mentionUsers.value = list
  } catch {
    mentionUsers.value = []
  }
}

/** 真实会话列表是异步到的：sessions 里出现群会话后再补成员，别因为 onLoad 时还没有 s 就跳过 */
watch(
  () => sessions.find((x) => x.id === currentId.value)?.group,
  (group) => {
    if (group && currentId.value) {
      mentionUsers.value = []
      void loadMentionUsers(currentId.value)
    }
  },
  { immediate: true },
)

/** 历史消息走接口；单聊仍按原设计只取近 5 条、不带系统提示 */
async function loadMessages() {
  try {
    const list = await messageApi.list(currentId.value)
    msgs.value = isGroupChat.value ? list : list.filter((m) => m.type !== 'system').slice(0, 5)
  } catch {
    msgs.value = []
    showToast({ title: '消息加载失败，下拉重试', icon: 'none' })
  }
  const target = hitMsgId.value
  if (target) {
    const index = msgs.value.findIndex((m) => String(m.id) === String(target))
    if (index >= 0) {
      setTimeout(() => {
        scrollTo.value = ''
        setTimeout(() => {
          scrollTo.value = `m${index}`
          // 描边 2.4 秒后撤掉，不把整段对话一直标成搜索命中
          setTimeout(() => (hitMsgId.value = null), 2400)
        }, 30)
      }, 60)
      return
    }
    hitMsgId.value = null
  }
  scrollToEnd(0)
}

function back() {
  uni.navigateBack()
}

/* 列表高度按条数算，最多 6 行；搜索命中一两条时不该留一大片空白 */
const fwdListH = computed(() =>
  fwdList.value.length ? Math.min(fwdList.value.length * 96, 560) : 140,
)

/* 搜索会把已选项过滤到看不见，所以按钮上方单独回显已选会话名 */
const chosenNames = computed(() => {
  const sel = sessions.filter((s) => forwardTo.value.includes(s.id)).map((s) => s.name)
  if (sel.length <= 3) return sel.join('、')
  return `${sel.slice(0, 3).join('、')} 等 ${sel.length} 个`
})

function openSecret() {
  secretOpen.value = true
}

function toggleSecret() {
  secretOn.value = !secretOn.value
  secretOpen.value = false
  showToast({ title: secretOn.value ? '密聊已开启' : '已关闭密聊', icon: 'none' })
}

function toSettings() {  uni.navigateTo({ url: `/pages/settings/settings?id=${currentId.value}` })
}

function toProfile(n: string) {
  if (!n) return
  uni.navigateTo({ url: `/pages/profile/profile?name=${n}` })
}

/**
 * H5 上 scroll-into-view 只滚到一小段（实测内容 907 只滚到 128，差 92px 没到位），
 * 直接找滚动容器置底才可靠；App 端结构不同，走上面的 scroll-into-view
 */
function pinToBottom() {
  if (typeof document === 'undefined') return
  const root = document.querySelector('.msgs')
  if (!root) return
  // 只在真正的滚动容器上置底：内层 uni-text 也满足 scrollHeight > clientHeight，会取错
  for (const el of Array.from(root.querySelectorAll('*'))) {
    const e = el as HTMLElement
    if (e.scrollHeight > e.clientHeight + 1 && /(auto|scroll)/.test(getComputedStyle(e).overflowY)) {
      e.scrollTop = e.scrollHeight
      return
    }
  }
}

/** 滚到底：scroll-into-view 只在值变化时生效，先清空再设，否则第二次之后不再滚动 */
function scrollToEnd(delay = 30) {
  scrollTo.value = ''
  setTimeout(() => {
    scrollTo.value = 'mEnd'
    pinToBottom()
  }, delay)
}

/** 从选择器拿本地路径、文件名和字节数；H5 的 File 有 name，App 路径按末段兜底 */
function pickedFile(res: any, fallbackName: string) {
  const files = Array.isArray(res?.tempFiles) ? res.tempFiles : res?.tempFiles ? [res.tempFiles] : []
  const f = files[0] || {}
  const path =
    f.path ||
    (Array.isArray(res?.tempFilePaths) ? res.tempFilePaths[0] : res?.tempFilePaths) ||
    ''
  const rawName = f.name || String(path).split('/').pop()?.split('?')[0] || fallbackName
  const file = typeof File !== 'undefined' && f instanceof File ? f : undefined
  return { path: String(path), name: String(rawName), size: Number(f.size || 0), file }
}

function fmtSize(n: number) {
  if (!n) return ''
  return n < 1024 ? `${n} B` : `${Math.round(n / 1024)} KB`
}

/* ---------- 图片 / 文件消息 ---------- */

function chooseImage(sourceType: 'album' | 'camera') {
  plusOpen.value = false
  emojiOpen.value = false
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: [sourceType],
    success: (res) => {
      const f = pickedFile(res, sourceType === 'camera' ? '拍摄照片.jpg' : '图片.jpg')
      if (f.path) void sendLocalFile('image', f.path, f.name, f.size, f.file)
    },
    fail: (err) => {
      if (!/cancel/i.test(String((err as any)?.errMsg || ''))) {
        showToast({ title: '未能选择图片，请重试', icon: 'none' })
      }
    },
  })
}

function chooseLocalFile() {
  plusOpen.value = false
  emojiOpen.value = false
  uni.chooseFile({
    count: 1,
    type: 'all',
    success: (res) => {
      const f = pickedFile(res, '文件')
      if (f.path) void sendLocalFile('file', f.path, f.name, f.size, f.file)
    },
    fail: (err) => {
      if (!/cancel/i.test(String((err as any)?.errMsg || ''))) {
        showToast({ title: '未能选择文件，请重试', icon: 'none' })
      }
    },
  })
}

/** 后端 spring.servlet.multipart.max-file-size 是 10MB，超过就别先上屏再等 500 */
const MAX_UPLOAD_BYTES = 10 * 1024 * 1024

/**
 * 和桌面同一套顺序：本地气泡先上屏（图片直接显示本地路径）→ 上传报进度 → 发消息 → 用返回值校正。
 * 取消时中止上传并移除气泡，不在会话里留一条不存在的文件。
 */
function sendLocalFile(type: 'image' | 'file', path: string, name: string, size: number, file?: File) {
  const convId = currentId.value
  if (!Number.isFinite(convId)) return
  if (size > MAX_UPLOAD_BYTES) {
    showToast({ title: `${type === 'image' ? '图片' : '文件'}不能超过 10 MB`, icon: 'none' })
    return
  }
  const tempId = -Date.now()
  const reply = replyTo.value && replyTo.value.id > 0 ? replyTo.value : null
  const quote = reply
    ? {
        id: String(reply.id),
        author: reply.name || '我',
        summary:
          reply.text ||
          (reply.type === 'file' ? `[文件] ${reply.fileName ?? ''}` : `[${reply.type}]`),
      }
    : undefined

  pendingUploads.set(tempId, { convId, type, path, name, size, file, quote })
  msgs.value.push({
    id: tempId,
    mine: true,
    time: nowTime(),
    type,
    text: type === 'image' ? '' : name,
    fileName: type === 'file' ? name : undefined,
    fileSize: fmtSize(size) || undefined,
    image: type === 'image' ? path : undefined,
    uploading: true,
    progress: 0,
    readCount: '未读',
    replyTo: quote,
  })
  replyTo.value = null
  plusOpen.value = false
  emojiOpen.value = false
  closeMention()
  scrollToEnd()
  runUpload(tempId)
}

/** 上传 → 发消息；失败保留气泡和原文件信息，重试复用同一条气泡 */
function runUpload(tempId: number) {
  const meta = pendingUploads.get(tempId)
  if (!meta) return
  const item = msgs.value.find((x) => x.id === tempId)
  if (!item) return
  item.failed = false
  item.uploading = true
  item.progress = 0
  item.text = meta.type === 'image' ? '' : meta.name

  const handle = fileApi.upload(meta.path, meta.name, meta.size, {
    file: meta.file,
    onProgress: (p) => {
      const row = msgs.value.find((x) => x.id === tempId)
      if (row) row.progress = p
    },
  })
  uploadTasks.set(tempId, handle.abort)

  handle.promise
    .then(async (up) => {
      uploadTasks.delete(tempId)
      const row = msgs.value.find((x) => x.id === tempId)
      if (!row) return
      row.uploading = false
      row.progress = 100
      const m = await messageApi.sendFile(
        meta.convId,
        up,
        meta.type,
        meta.quote?.id,
        String(tempId),
      )
      pendingUploads.delete(tempId)
      const at = msgs.value.findIndex((x) => x.id === tempId)
      if (at >= 0) {
        msgs.value[at] = {
          ...m,
          image: m.image || (meta.type === 'image' ? up.fileUrl || meta.path : undefined),
          replyTo: m.replyTo ?? meta.quote,
        }
      }
      touchSession(
        meta.convId,
        meta.type === 'image' ? '[图片]' : `[文件] ${up.fileName}`,
        m.time || nowTime(),
      )
    })
    .catch((err) => {
      uploadTasks.delete(tempId)
      if (err instanceof UploadCanceledError) return
      if (err && (err as { code?: number }).code === 401) {
        const row = msgs.value.find((x) => x.id === tempId)
        if (row) {
          row.uploading = false
          row.failed = false
          row.text = '登录已失效'
        }
        showToast({ title: '登录已失效，请重新登录', icon: 'none' })
        setTimeout(() => uni.reLaunch({ url: '/pages/login/login' }), 600)
        return
      }
      const row = msgs.value.find((x) => x.id === tempId)
      if (row) {
        row.uploading = false
        row.failed = true
        row.text = '发送失败'
      }
      showToast({ title: '文件发送失败，点重试再传', icon: 'none' })
    })
}

function retryUpload(m: Msg) {
  if (!pendingUploads.has(m.id)) {
    showToast({ title: '原文件已失效，请重新选择', icon: 'none' })
    return
  }
  runUpload(m.id)
}

function cancelUpload(m: Msg) {
  const abort = uploadTasks.get(m.id)
  if (!abort) return
  abort()
  uploadTasks.delete(m.id)
  pendingUploads.delete(m.id)
  const at = msgs.value.findIndex((x) => x.id === m.id)
  if (at >= 0) msgs.value.splice(at, 1)
  scrollToEnd(0)
  showToast({ title: '已取消上传', icon: 'none' })
}

function send() {
  const t = draft.value.trim()
  if (!t) return
  const tempId = -Date.now()
  const secret = secretOn.value
  // 引用只认已落库消息：临时负数 id 发给后端找不到原消息
  const reply = replyTo.value && replyTo.value.id > 0 ? replyTo.value : null
  // 正文里已经删掉的 @昵称 不再带提及元数据，避免看不见的提及继续通知别人
  const mentions = selectedMentions.value.filter((u) => t.includes(`@${u.name}`))
  msgs.value.push({
    id: tempId,
    mine: true,
    time: nowTime(),
    type: 'text',
    text: t,
    readCount: '未读',
    secret,
    replyTo: reply
      ? { id: String(reply.id), author: reply.name || '我', summary: reply.text || `[${reply.type}]` }
      : undefined,
  })
  draft.value = ''
  selectedMentions.value = []
  replyTo.value = null
  closeMention()
  plusOpen.value = false
  emojiOpen.value = false
  scrollToEnd()

  /* 先上屏再落接口：网络慢时输入不卡；失败保留气泡并提示，用户能看到自己发过什么 */
  void messageApi
    .send(currentId.value, t, mentions, reply?.id, String(tempId))
    .then((m) => {
      const at = msgs.value.findIndex((x) => x.id === tempId)
      if (at >= 0) {
        const quote = reply
          ? { id: String(reply.id), author: reply.name || '我', summary: reply.text || `[${reply.type}]` }
          : undefined
        msgs.value[at] = { ...m, secret: secret || undefined, replyTo: m.replyTo ?? quote }
      }
      touchSession(currentId.value, secret ? '[密聊] 新消息' : t, m.time || nowTime())
    })
    .catch(() => {
      showToast({ title: '发送失败，请重试', icon: 'none' })
    })
}

/* 面板一展开消息区就变矮，滚动位置不跟过去会露出半行气泡，所以必须重新贴底 */
watch([plusOpen, emojiOpen, mentionOpen], ([plus, emoji, mention]) => {
  if (!plus && !emoji && !mention) return
  nextTick(() => setTimeout(() => scrollToEnd(0), 80))
})

/* 输入框随内容长高同样会顶掉底部消息，跟着贴底；
   等 uni-textarea 把高度算完再滚，连续打字时只保留最后一次 */
let draftTimer: ReturnType<typeof setTimeout> | null = null
watch(draft, (v) => {
  saveDraft(currentId.value, v)
  if (draftTimer) clearTimeout(draftTimer)
  draftTimer = setTimeout(() => scrollToEnd(0), 130)
})

function togglePlus() {
  plusOpen.value = !plusOpen.value
  if (plusOpen.value) {
    emojiOpen.value = false
    closeMention()
  }
}

function toggleEmoji() {
  emojiOpen.value = !emojiOpen.value
  if (emojiOpen.value) {
    plusOpen.value = false
    closeMention()
  }
}

function pickEmoji(e: string) {
  draft.value += e
}

/* ---------- @ 成员选择 ---------- */
function caretPos(): number {
  if (typeof document === 'undefined') return draft.value.length
  const el = document.activeElement as HTMLTextAreaElement | null
  if (el && el.tagName === 'TEXTAREA' && typeof el.selectionStart === 'number') {
    return el.selectionStart
  }
  return draft.value.length
}

function closeMention() {
  mentionOpen.value = false
  mentionQuery.value = ''
  mentionAt.value = -1
}

/** 光标前的 @ 到光标之间没有空白才算选人；邮箱/正文里的 @ 不弹 */
function syncMentionFromCaret() {
  if (!mentionUsers.value.length) {
    closeMention()
    return
  }
  const caret = caretPos()
  const before = draft.value.slice(0, caret)
  const at = before.lastIndexOf('@')
  if (at < 0) {
    closeMention()
    return
  }
  const query = before.slice(at + 1)
  const prev = before[at - 1]
  if (query.includes('\n') || query.includes(' ') || query.length > 20 || (prev && !/\s/.test(prev))) {
    closeMention()
    return
  }
  mentionAt.value = at
  mentionCaret.value = caret
  mentionQuery.value = query
  mentionOpen.value = true
}

function onComposerInput() {
  syncMentionFromCaret()
}

/** 点「提及」：没有成员就退回普通 @，不弹空面板 */
function startMention() {
  plusOpen.value = false
  emojiOpen.value = false
  if (!mentionUsers.value.length) {
    showToast({ title: '当前会话暂无可提及成员', icon: 'none' })
    draft.value += '@'
    return
  }
  if (draft.value.endsWith('@')) {
    mentionAt.value = draft.value.length - 1
    mentionCaret.value = draft.value.length
  } else {
    draft.value += `${draft.value && !/\s$/.test(draft.value) ? ' ' : ''}@`
    mentionAt.value = draft.value.length - 1
    mentionCaret.value = draft.value.length
  }
  mentionQuery.value = ''
  mentionOpen.value = true
}

function pickMention(user: MentionUser) {
  if (mentionAt.value < 0) return
  const token = `@${user.name} `
  draft.value = draft.value.slice(0, mentionAt.value) + token + draft.value.slice(mentionCaret.value)
  if (!selectedMentions.value.some((u) => u.userId === user.userId)) {
    selectedMentions.value.push(user)
  }
  closeMention()
}

function openActs(m: Msg, fromLongPress = false) {
  if (m.type === 'system') return
  actMsg.value = m
  if (fromLongPress) {
    longPressAct = true
    actsReady.value = false
    ignoreCloseUntil = Date.now() + 2000
  }
}

function onBubbleTouchEnd() {
  if (!longPressAct) return
  longPressAct = false
  // 松手合成的 tap 紧跟在 touchend 后，700ms 后再让动作可用，避免误触第一条「回复」
  setTimeout(() => (actsReady.value = true), 700)
}

function closeActs() {
  if (Date.now() < ignoreCloseUntil) return
  actMsg.value = null
}

/** 长按面板刚出现时，所有动作先锁 700ms，避免松手 tap 直接点到第一项 */
function canAct() {
  return actsReady.value
}

function actReply() {
  if (!canAct() || !actMsg.value) return
  replyTo.value = actMsg.value
  actMsg.value = null
}

function actCopy() {
  if (!canAct()) return
  uni.setClipboardData({
    data: actMsg.value?.text ?? '',
    success: () => showToast({ title: '已复制', icon: 'none' }),
  })
  actMsg.value = null
}

function actForward() {
  if (!canAct()) return
  forwardOpen.value = true
  forwardTo.value = []
  fq.value = ''
}

function toggleTo(id: number) {
  const at = forwardTo.value.indexOf(id)
  if (at >= 0) forwardTo.value.splice(at, 1)
  else forwardTo.value.push(id)
}

function closeForward() {
  forwardOpen.value = false
  forwardTo.value = []
  actMsg.value = null
}

/** 转发必须真的写进目标会话，不能只改列表摘要；失败会话保留给用户重试 */
async function doForward() {
  const m = actMsg.value
  if (!m || !forwardTo.value.length) return
  const txt =
    m.type === 'image'
      ? '[图片]'
      : m.type === 'file'
        ? `[文件] ${m.fileName ?? ''}`
        : (m.text ?? '')
  if (!txt) return
  const targets = sessions.filter((s) => forwardTo.value.includes(s.id))
  const results = await Promise.allSettled(targets.map((s) => messageApi.send(s.id, `[转发] ${txt}`)))
  const ok = targets.filter((_, i) => results[i].status === 'fulfilled')
  const failed = targets.filter((_, i) => results[i].status === 'rejected')
  const t = nowTime()
  for (const s of ok) touchSession(s.id, `[转发] ${txt}`, t)
  forwardTo.value = failed.map((s) => s.id)
  if (failed.length) {
    showToast({ title: `${failed.length} 个会话转发失败，可重试`, icon: 'none' })
    return
  }
  forwardOpen.value = false
  actMsg.value = null
  showToast({ title: `已转发给 ${ok.length} 个会话`, icon: 'none' })
}

function actRecall() {
  if (!canAct() || !actMsg.value) return
  const id = actMsg.value.id
  msgs.value = msgs.value.filter((m) => m.id !== id)
  actMsg.value = null
  void messageApi.recall(currentId.value, id).catch(() => {})
  showToast({ title: '已撤回', icon: 'none' })
}

function actDelete() {
  if (!canAct() || !actMsg.value) return
  const id = actMsg.value.id
  msgs.value = msgs.value.filter((m) => m.id !== id)
  actMsg.value = null
}

function openViewer(m: Msg) {
  viewer.value = m
}

function nowTime() {
  const d = new Date()
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

function plusTap(label: string) {
  if (label === '相册') {
    chooseImage('album')
    return
  }
  if (label === '拍摄') {
    chooseImage('camera')
    return
  }
  if (label === '文件') {
    chooseLocalFile()
    return
  }
  startMention()
}
</script>

<style scoped>
.chat {
  position: relative;
  background: var(--bg-body);
}

.status {
  flex: none;
  height: var(--h-status);
  background: var(--bg-card);
}

.nav {
  flex: none;
  height: var(--h-nav);
  padding: 0 var(--sp-1);
  display: flex;
  align-items: center;
  background: var(--bg-card);
  border-bottom: 1rpx solid var(--bd-2);
}

.nav__back,
.nav__acts .ibtn {
  width: 88rpx;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}

.nav__back:active,
.nav__acts .ibtn:active {
  background: var(--bg-soft);
}

.nav__mid {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2rpx;
  /* 左侧 1 个 88rpx 按钮、右侧 2 个，补偿 (176-88)/2 = 44rpx，保证标题真正居中 */
  margin-right: -88rpx;
}

.nav__row {
  display: flex;
  align-items: center;
  gap: 10rpx;
  min-width: 0;
}

.nav__badge {
  flex: none;
  height: 30rpx;
  padding: 0 10rpx;
  border-radius: var(--r-full);
  background: var(--c-brand);
  color: #fff;
  font-size: var(--fs-11);
  line-height: 30rpx;
}

.nav__title {
  font-size: var(--fs-15);
  font-weight: 600;
  color: var(--t-1);
  max-width: 340rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.nav__sub {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.nav__sub--online {
  color: var(--c-success);
}

.nav__acts {
  display: flex;
  align-items: center;
}

/* 消息区 */
.msgs {
  flex: 1;
  min-height: 0;
  padding: var(--sp-3) var(--sp-3) var(--sp-2);
}

.tips {
  display: flex;
  justify-content: center;
  padding: var(--sp-2) 0 var(--sp-3);
}

/* 时间分隔不做胶囊：浅灰底压在 --bg-body 上几乎看不出边界，
   纯文字居中更接近钉钉/飞书，也不额外抢注意力 */
.tips__txt {
  font-size: var(--fs-12);
  color: var(--t-3);
}

.mrow {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-2);
  margin-bottom: var(--sp-3);
}

.mrow--mine {
  justify-content: flex-end;
}

/* 他人消息：头像下移 46rpx 跳过昵称行，使头像顶部与气泡顶部齐平（变量见 global.scss） */
.mrow__av {
  margin-top: var(--h-msg-avatar-offset);
}

.mrow--sys {
  justify-content: center;
}

.sys {
  flex: 1;
  display: flex;
  justify-content: center;
  padding: var(--sp-1) 0;
}

.sys__txt {
  max-width: 520rpx;
  font-size: var(--fs-11);
  color: var(--t-3);
  text-align: center;
  line-height: 1.5;
}

.mbody {
  /* 头像 36px + 间距 8px 必须先让出来，否则图片/文件消息会把头像挤到气泡上 */
  max-width: min(520rpx, calc(100% - 44px));
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.mrow--mine .mbody {
  align-items: flex-end;
}

/* 昵称+时间行：高度取 --h-msg-srow，头像偏移量按这一行算 */
.mbody__srow {
  height: var(--h-msg-srow);
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: var(--sp-msg-srow-mb);
}

.mbody__name {
  font-size: var(--fs-12);
  color: var(--t-2);
  line-height: 1;
  padding-left: 4rpx;
}

.mbody__stime {
  font-size: var(--fs-12);
  color: var(--t-3);
  line-height: 1;
}

.bubble {
  max-width: 100%;
  padding: 18rpx var(--sp-3);
  /* 统一气泡形状（与 Web 端、原型一致）：12px 圆角，靠头像那一角切到 4px（rpx 由 token 换算） */
  border-radius: var(--xf-radius-bubble-notch) var(--xf-radius-bubble) var(--xf-radius-bubble)
    var(--xf-radius-bubble);
  background: var(--bg-card);
  box-shadow: var(--xf-shadow-1);
}

.bubble--mine {
  background: var(--c-brand);
  /* 己方：头像在右侧，切角换到右上 */
  border-radius: var(--xf-radius-bubble) var(--xf-radius-bubble-notch) var(--xf-radius-bubble)
    var(--xf-radius-bubble);
}

/* 搜索命中：只给气泡描一圈品牌色，2.4 秒后自动撤掉，不改变整行布局 */
.mrow--hit .bubble {
  box-shadow: 0 0 0 2rpx var(--c-brand);
}

.bubble--image {
  padding: 6rpx;
  background: var(--bg-card);
  border-radius: var(--xf-radius-bubble);
}

/* 引用摘要：白卡 + 细边贴在气泡上方，和桌面端同一层级；不嵌进气泡也不做左侧彩条 */
.quote {
  display: flex;
  flex-direction: column;
  gap: 4rpx;
  /* 定宽 + 上限，避免 nowrap 摘要把 shrink-to-fit 气泡顶出屏幕；390pt 下约 210px */
  width: 420rpx;
  max-width: 100%;
  box-sizing: border-box;
  margin-bottom: 8rpx;
  padding: 16rpx 20rpx;
  border-radius: var(--xf-radius-md);
  background: var(--xf-bg-soft);
}

.quote__author {
  font-size: var(--fs-11);
  color: var(--t-3);
  line-height: 1.2;
}

.quote__txt {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--fs-13);
  color: var(--t-2);
  line-height: 1.3;
}

.bubble__txt {
  font-size: var(--fs-14);
  color: var(--t-1);
  line-height: 1.5;
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.bubble__txt--mine {
  color: var(--xf-text-inverse);
}

.bubble__tag {
  display: inline-block;
  margin-right: 8rpx;
  padding: 0 8rpx;
  border-radius: 4rpx;
  background: var(--c-warning-light);
  color: var(--c-warning);
  font-size: var(--fs-11);
  font-weight: 600;
  line-height: 32rpx;
  vertical-align: 1rpx;
}

.bubble__tag--mine {
  background: rgba(255, 255, 255, 0.22);
  color: #fff;
}

.mbody__meta {
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 0 4rpx;
  margin-top: 8rpx;
}

/* 气泡下的时间与已读属于「可核对」的信息，不该小到看不见：12pt + t-3 */
.mbody__time {
  font-size: var(--fs-12);
  color: var(--t-3);
}

.mbody__read {
  font-size: var(--fs-12);
  color: var(--t-3);
}

.mbody__secret {
  font-size: var(--fs-11);
  color: var(--c-brand);
}

/* 图片消息 */
.imgmsg {
  width: 300rpx;
  max-width: 100%;
  position: relative;
}

.imgmsg__mask {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  height: 200rpx;
  border-radius: var(--r-2);
  background: var(--xf-bg-mask);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--sp-1);
}

.imgmsg__prog {
  font-size: var(--fs-11);
  color: var(--xf-text-inverse);
}

.imgmsg__cancel-txt {
  font-size: var(--fs-11);
  color: var(--xf-text-inverse);
  padding: var(--sp-1) var(--sp-2);
  border: 1rpx solid var(--xf-text-inverse);
  border-radius: var(--r-2);
}

.imgmsg__img,
.imgmsg__ph {
  width: 100%;
  height: 200rpx;
  border-radius: var(--r-2);
  display: block;
  overflow: hidden;
}

.imgmsg__ph {
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  justify-content: center;
}

.imgmsg__cap {
  display: block;
  padding: var(--sp-1) 6rpx 4rpx;
  font-size: var(--fs-11);
  color: var(--t-3);
}

/* 文件消息 */
.filemsg {
  width: 400rpx;
  max-width: 100%;
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.filemsg__ico {
  flex: none;
  width: 64rpx;
  height: 64rpx;
  border-radius: var(--r-2);
  background: var(--c-brand-light);
  display: flex;
  align-items: center;
  justify-content: center;
}

.filemsg__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.filemsg__name {
  font-size: var(--fs-12);
  color: var(--t-1);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.filemsg__size {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.filemsg__size--fail {
  color: var(--c-danger);
}

.filemsg__cancel {
  flex: none;
  padding: var(--sp-1) var(--sp-2);
  border: 1rpx solid var(--bd-2);
  border-radius: var(--r-2);
  display: flex;
  align-items: center;
}

.filemsg__cancel-txt {
  font-size: var(--fs-11);
  color: var(--c-brand);
}

/* 己方文件气泡是蓝底，按钮和失败文案必须反白，否则品牌色文字直接消失 */
.bubble--mine .filemsg__size {
  color: var(--xf-text-inverse);
  opacity: 0.82;
}

.bubble--mine .filemsg__size--fail {
  color: var(--xf-text-inverse);
  opacity: 1;
}

.bubble--mine .filemsg__cancel {
  border-color: var(--xf-text-inverse);
}

.bubble--mine .filemsg__cancel-txt {
  color: var(--xf-text-inverse);
}

/* 滚到底的落点：留够呼吸，不然最后一条的回执会顶在输入栏上 */
.msgs__end {
  height: var(--sp-4);
}

/* 表情按钮收在输入框右侧内部，避免多行输入时浮在框外 */
.composer__emoji {
  flex: none;
  width: 88rpx;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}

.composer__emoji:active {
  background: var(--bg-soft);
}

.emoji {
  flex: none;
  /* 5 行 × 64rpx + 顶部间距 16rpx，45 个表情（9 列）正好铺满，不出现半行裁切 */
  height: 336rpx;
  padding: var(--sp-2) var(--sp-2) 0;
  background: var(--bg-card);
  border-top: 1rpx solid var(--bd-2);
  display: flex;
  flex-wrap: wrap;
  align-content: flex-start;
  overflow-y: auto;
}

.emoji__item {
  width: 11.111%;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40rpx;
  border-radius: var(--r-1);
}

.emoji__item:active {
  background: var(--bg-soft);
}

.acts {
  position: absolute;
  inset: 0;
  z-index: 20;
  background: rgba(0, 0, 0, 0.42);
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  gap: var(--sp-2);
  padding: var(--sp-3) var(--sp-3) calc(var(--sp-4) + var(--safe-bottom));
}

.acts__card {
  background: var(--bg-card);
  border-radius: var(--r-3);
  overflow: hidden;
}

.acts__item {
  height: 104rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-bottom: 1rpx solid var(--bd-2);
}

.acts__item:last-child {
  border-bottom: 0;
}

.acts__item:active {
  background: var(--bg-soft);
}

.acts__txt {
  font-size: var(--fs-14);
  color: var(--t-1);
}

.acts__txt--danger {
  color: var(--c-danger);
}

.acts__cancel {
  height: 104rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-card);
  border-radius: var(--r-3);
}

.acts__cancel:active {
  background: var(--bg-soft);
}

.viewer {
  position: absolute;
  inset: 0;
  z-index: 30;
  /* 全屏看图就该是纯黑底，留透明度会把下面的消息透出来，看着像没盖住 */
  background: var(--viewer-bg);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--sp-3);
}

/* 全屏预览就要撑住宽度，560rpx 的小方块看着像缩略图 */
.viewer__img,
.viewer__ph {
  width: calc(100% - var(--sp-6));
  height: 640rpx;
  border-radius: var(--r-2);
}
.viewer__ph {
  background: var(--viewer-plate);
  display: flex;
  align-items: center;
  justify-content: center;
}

.viewer__cap {
  font-size: var(--fs-13);
  color: rgba(255, 255, 255, 0.86);
}

.viewer__close {
  position: absolute;
  top: calc(var(--h-status) + var(--sp-2));
  right: var(--sp-2);
  width: 88rpx;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.14);
}

.plus {
  flex: none;
  padding: var(--sp-3) var(--sp-3) var(--sp-2);
  background: var(--bg-card);
  border-top: 1rpx solid var(--bd-2);
  display: flex;
  flex-wrap: wrap;
}

.plus__item {
  width: 25%;
  padding: var(--sp-2) 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
}

.plus__ico {
  width: 96rpx;
  height: 96rpx;
  border-radius: var(--r-3);
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  justify-content: center;
}

.plus__label {
  font-size: var(--fs-11);
  color: var(--t-2);
}

/* @ 成员面板：与会话行同高、白底细分隔，和桌面端选择器保持同一套视觉 */
.mention {
  flex: none;
  background: var(--bg-card);
  border-top: 1rpx solid var(--bd-2);
}

.mention__list {
  padding: var(--sp-1) var(--sp-2);
}

.mention__row {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  height: 88rpx;
  padding: 0 var(--sp-1);
  border-radius: var(--r-1);
}

.mention__row:active {
  background: var(--bg-soft);
}

.mention__name {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-14);
  color: var(--t-1);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.mention__empty {
  height: 120rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.mention__empty-txt {
  font-size: var(--fs-13);
  color: var(--t-3);
}

.mention__foot {
  padding: 0 var(--sp-3) var(--sp-1);
  border-top: 1rpx solid var(--bd-2);
}

.mention__foot-txt {
  font-size: var(--fs-11);
  color: var(--t-4);
}

/* 输入区：按钮 88rpx（44pt）符合触控最小尺寸 */
/* 引用条：和桌面端共用“回复 姓名：摘要”的信息顺序，进输入区就知道在回哪条 */
.replybar {
  flex: none;
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  margin: var(--sp-2) var(--sp-3) 0;
  padding: 12rpx var(--sp-2);
  border: 1rpx solid var(--bd-1);
  border-radius: var(--r-2);
  background: var(--bg-soft);
}

.replybar__body {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--fs-12);
  color: var(--t-2);
}

.replybar__name {
  color: var(--t-1);
  font-weight: 500;
}

.replybar__txt {
  color: var(--t-2);
}

.replybar__close {
  flex: none;
  width: 44rpx;
  height: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 输入区外壳：引用条和输入行同属一块白底，与桌面 Composer 结构一致 */
.composer-wrap {
  flex: none;
  padding-bottom: var(--safe-bottom);
  background: var(--bg-card);
  border-top: 1rpx solid var(--bd-2);
}

.composer {
  flex: none;
  display: flex;
  align-items: flex-end;
  gap: var(--sp-2);
  padding: var(--sp-2) var(--sp-3);
}

.composer__plus {
  flex: none;
  width: 88rpx;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.composer__field {
  flex: 1;
  min-width: 0;
  padding: 6rpx 0 6rpx var(--sp-2);
  border-radius: var(--r-2);
  background: var(--bg-soft);
  display: flex;
  align-items: flex-end;
  gap: 8rpx;
}

.composer__input {
  flex: 1;
  min-width: 0;
  height: 48rpx;
  min-height: 48rpx;
  font-size: var(--fs-14);
  color: var(--t-1);
  background: transparent;
  line-height: 48rpx;
}

.composer__ph {
  color: var(--t-4);
  font-size: var(--fs-13);
}

.composer__send {
  flex: none;
  height: 88rpx;
  min-width: 116rpx;
  padding: 0 var(--sp-3);
  border-radius: var(--r-2);
  background: var(--bg-soft);
  border: 1rpx solid var(--bd-1);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.15s;
}

.composer__send--on {
  background: var(--c-brand);
  border-color: var(--c-brand);
}

.composer__send-txt {
  font-size: var(--fs-13);
  font-weight: 600;
  color: var(--t-3);
  line-height: 1;
}

.composer__send--on .composer__send-txt {
  color: #fff;
}

/* 密聊状态条：贴在导航下的一条提示，不占消息区滚动空间 */
.secretbar {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  height: 64rpx;
  background: var(--c-brand-light);
  border-bottom: 1rpx solid var(--bd-2);
}

.secretbar__txt {
  font-size: var(--fs-12);
  color: var(--c-brand);
}

/* 密聊面板 */
.sc {
  padding: 0 var(--sp-4) var(--sp-3);
}

.sc__head {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-2) 0 var(--sp-3);
}

.sc__ico {
  flex: none;
  width: 88rpx;
  height: 88rpx;
  border-radius: var(--r-3);
  background: var(--c-brand);
  display: flex;
  align-items: center;
  justify-content: center;
}

.sc__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.sc__ttl {
  font-size: var(--fs-15);
  font-weight: 600;
  color: var(--t-1);
}

.sc__cur {
  font-size: var(--fs-12);
  color: var(--t-3);
}

.sc__tip {
  display: flex;
  align-items: flex-start;
  gap: 10rpx;
  padding: 10rpx 0;
}

.sc__tip-txt {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-13);
  color: var(--t-2);
  line-height: 1.45;
}

.sc__btn {
  height: 104rpx;
  margin-top: var(--sp-2);
  border-radius: var(--r-2);
  background: var(--c-brand);
  display: flex;
  align-items: center;
  justify-content: center;
}

.sc__btn--off {
  background: var(--bg-soft);
  border: 1rpx solid var(--bd-1);
}

.sc__btn-txt {
  font-size: var(--fs-15);
  font-weight: 600;
  color: #fff;
}

.sc__btn--off .sc__btn-txt {
  color: var(--t-2);
}

/* 转发会话选择器 */
.fwd {
  padding: 0 var(--sp-3) var(--sp-3);
}

.fwd__search {
  display: flex;
  align-items: center;
  gap: 10rpx;
  height: 72rpx;
  padding: 0 var(--sp-2);
  border-radius: var(--r-2);
  background: var(--bg-soft);
}

.fwd__input {
  flex: 1;
  min-width: 0;
  height: 72rpx;
  font-size: var(--fs-13);
  color: var(--t-1);
}

.fwd__ph {
  color: var(--t-4);
}

.fwd__list {
  margin-top: var(--sp-2);
}

.fwd__row {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  height: 96rpx;
}

.fwd__row:active {
  background: var(--bg-soft);
}

.fwd__name {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-14);
  color: var(--t-1);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.fwd__box {
  flex: none;
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  border: 2rpx solid var(--bd-1);
  display: flex;
  align-items: center;
  justify-content: center;
}

.fwd__box--on {
  background: var(--c-brand);
  border-color: var(--c-brand);
}

.fwd__empty {
  padding: var(--sp-4) 0;
  text-align: center;
}

.fwd__empty-txt {
  font-size: var(--fs-13);
  color: var(--t-3);
}

.fwd__chosen {
  margin-top: var(--sp-2);
  padding: 0 4rpx;
}

.fwd__chosen-txt {
  font-size: var(--fs-12);
  color: var(--t-3);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.fwd__btn {
  height: 104rpx;
  margin-top: var(--sp-2);
  border-radius: var(--r-2);
  background: var(--c-brand);
  display: flex;
  align-items: center;
  justify-content: center;
}

.fwd__btn--off {
  background: var(--c-brand-light);
}

.fwd__btn-txt {
  font-size: var(--fs-15);
  font-weight: 600;
  color: #fff;
}

.fwd__btn--off .fwd__btn-txt {
  color: var(--t-3);
}
</style>
