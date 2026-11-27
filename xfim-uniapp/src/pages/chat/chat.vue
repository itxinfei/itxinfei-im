<template>
  <view class="xf-app chat" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <view class="nav">
      <view class="nav__back" @tap="back">
        <XIcon name="chevronLeft" :size="22" color="var(--t-1)" :stroke-width="2.2" />
      </view>
      <view class="nav__mid">
        <view class="nav__row">
          <text class="nav__title">{{ title }}</text>
          <text v-if="secretOn" class="nav__badge">密聊</text>
        </view>
        <text class="nav__sub" :class="{ 'nav__sub--online': !isGroupChat }">{{ subtitle }}</text>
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
        :class="{ 'mrow--mine': m.mine, 'mrow--sys': m.type === 'system' }"
      >
        <view v-if="!m.mine && m.type !== 'system'" class="mrow__av" @tap="toProfile(m.name || '')">
          <XAvatar :name="m.name || ''" :size="36" />
        </view>

        <view v-if="m.type === 'system'" class="sys">
          <text class="sys__txt">{{ m.text }}</text>
        </view>

        <view v-else class="mbody">
          <view v-if="!m.mine && m.name" class="mbody__srow">
            <text class="mbody__name">{{ m.name }}</text>
            <text class="mbody__stime">{{ m.time }}</text>
          </view>

          <view
            class="bubble"
            :class="{ 'bubble--mine': m.mine, 'bubble--image': m.type === 'image' }"
            @longpress="openActs(m)"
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
              <text class="imgmsg__cap">{{ m.text }}</text>
            </view>

            <view v-else-if="m.type === 'file'" class="filemsg">
              <view class="filemsg__ico">
                <XIcon name="file" :size="20" color="var(--c-brand)" />
              </view>
              <view class="filemsg__info">
                <text class="filemsg__name">{{ m.fileName }}</text>
                <text class="filemsg__size">{{ m.fileSize }}</text>
              </view>
              <XIcon name="download" :size="18" color="var(--t-3)" />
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
          <XAvatar :name="me.avatar" :size="36" />
        </view>
      </view>

      <view id="mEnd" class="msgs__end" />
    </scroll-view>

    <view v-if="plusOpen" class="plus">
      <view v-for="p in plusItems" :key="p.label" class="plus__item" @tap="plusTap(p.label)">
        <view class="plus__ico">
          <XIcon :name="p.icon" :size="22" :color="p.color" />
        </view>
        <text class="plus__label">{{ p.label }}</text>
      </view>
    </view>

    <view v-if="emojiOpen" class="emoji">
      <view v-for="e in EMOJIS" :key="e" class="emoji__item" @tap="pickEmoji(e)">{{ e }}</view>
    </view>

    <view v-if="actMsg" class="acts" @tap="actMsg = null">
      <view class="acts__card" @tap.stop>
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
      <view class="acts__cancel" @tap="actMsg = null">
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
import { messageApi } from '@/api'
import { markRead, sessions, touchSession } from '@/store/im'
import { me } from '@/store/me'

const subtitle = ref('8 人 · 3 人在线')
const currentId = ref(0)
/* 标题从响应式会话表读，群改名后返回聊天页立刻能看到新名字 */
const title = computed(
  () => sessions.find((x) => x.id === currentId.value)?.name ?? '产品需求评审群',
)
const msgs = ref<Msg[]>([])
const draft = ref('')
const plusOpen = ref(false)
const emojiOpen = ref(false)
const actMsg = ref<Msg | null>(null)
const viewer = ref<Msg | null>(null)
const scrollTo = ref('')
const secretOpen = ref(false)
const secretOn = ref(false)
const forwardOpen = ref(false)
const forwardTo = ref<number[]>([])
const fq = ref('')

/* 会话选择器：转发给自己所在的会话没有意义，先排掉；搜索按名字过滤 */
const fwdList = computed(() => {
  const base = sessions.filter((s) => s.id !== currentId.value)
  const k = fq.value.trim()
  if (!k) return base
  return base.filter((s) => s.name.includes(k))
})

const SECRET_TIPS = ['消息仅在当前两台设备间加密传输', '发出后 60 秒自动销毁，不落云端', '对方截屏会在本会话内提示']

/** 单聊的副标题是「在线」，用绿色表达；群聊的「N 人在线」保持次要灰 */
const isGroupChat = computed(() => !!sessions.find((x) => x.id === currentId.value)?.group)

const EMOJIS = [
  '😀', '😄', '😁', '😆', '😅', '😂', '🙂', '😊', '😇',
  '🥰', '😍', '🤩', '😘', '😗', '😚', '😋', '😜', '🤪',
  '🤗', '🤔', '🤨', '😐', '😑', '😶', '🙄', '😏', '😣',
  '😥', '😮', '🤐', '😯', '😪', '😫', '🥱', '😴', '😌',
  '🤓', '😎', '🤯', '😳', '🥺', '😢', '😭', '😤', '😠',
]

/* 图标按语义上色，底面统一，八个入口才分得清又不至于花 */
const plusItems = [
  { label: '相册', icon: 'image', color: 'var(--c-brand)' },
  { label: '拍摄', icon: 'camera', color: 'var(--c-brand)' },
  { label: '文件', icon: 'attach', color: 'var(--c-cyan)' },
  { label: '位置', icon: 'pin', color: 'var(--c-purple)' },
  { label: '文档', icon: 'docs', color: 'var(--c-brand)' },
  { label: '待办', icon: 'checkCircle', color: 'var(--c-success)' },
  { label: '会议', icon: 'video', color: 'var(--c-purple)' },
  { label: '妙记', icon: 'flame', color: 'var(--c-pink)' },
]

onLoad((q) => {
  const id = Number(q?.id ?? 0)
  currentId.value = id
  markRead(id)
  const s = sessions.find((x) => x.id === id)
  subtitle.value = s && !s.group ? '在线' : '8 人 · 3 人在线'
  void loadMessages()
  // 首帧渲染慢，隔一会儿再贴一次底，避免进会话时最后一行被输入栏压住
  scrollToEnd(80)
  setTimeout(() => scrollToEnd(0), 320)
})

/** 历史消息走接口；单聊仍按原设计只取近 5 条、不带系统提示 */
async function loadMessages() {
  try {
    const list = await messageApi.list(currentId.value)
    msgs.value = isGroupChat.value ? list : list.filter((m) => m.type !== 'system').slice(0, 5)
  } catch {
    msgs.value = []
    showToast({ title: '消息加载失败，下拉重试', icon: 'none' })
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

function send() {
  const t = draft.value.trim()
  if (!t) return
  const tempId = -Date.now()
  const secret = secretOn.value
  msgs.value.push({
    id: tempId,
    mine: true,
    time: nowTime(),
    type: 'text',
    text: t,
    readCount: '未读',
    secret,
  })
  draft.value = ''
  plusOpen.value = false
  emojiOpen.value = false
  scrollToEnd()

  /* 先上屏再落接口：网络慢时输入不卡；失败保留气泡并提示，用户能看到自己发过什么 */
  void messageApi
    .send(currentId.value, t)
    .then((m) => {
      const at = msgs.value.findIndex((x) => x.id === tempId)
      if (at >= 0) msgs.value[at] = { ...m, secret: secret || undefined }
      touchSession(currentId.value, secret ? '[密聊] 新消息' : t, m.time || nowTime())
    })
    .catch(() => {
      showToast({ title: '发送失败，请重试', icon: 'none' })
    })
}

/* 面板一展开消息区就变矮，滚动位置不跟过去会露出半行气泡，所以必须重新贴底 */
watch([plusOpen, emojiOpen], ([plus, emoji]) => {
  if (!plus && !emoji) return
  nextTick(() => setTimeout(() => scrollToEnd(0), 80))
})

/* 输入框随内容长高同样会顶掉底部消息，跟着贴底；
   等 uni-textarea 把高度算完再滚，连续打字时只保留最后一次 */
let draftTimer: ReturnType<typeof setTimeout> | null = null
watch(draft, () => {
  if (draftTimer) clearTimeout(draftTimer)
  draftTimer = setTimeout(() => scrollToEnd(0), 130)
})

function togglePlus() {
  plusOpen.value = !plusOpen.value
  if (plusOpen.value) emojiOpen.value = false
}

function toggleEmoji() {
  emojiOpen.value = !emojiOpen.value
  if (emojiOpen.value) plusOpen.value = false
}

function pickEmoji(e: string) {
  draft.value += e
}

function openActs(m: Msg) {
  if (m.type === 'system') return
  actMsg.value = m
}

function actCopy() {
  uni.setClipboardData({
    data: actMsg.value?.text ?? '',
    success: () => showToast({ title: '已复制', icon: 'none' }),
  })
  actMsg.value = null
}

function actForward() {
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

/** 转发真改会话摘要：回到列表能看到「[转发] …」和时间更新，不是只在原地弹个提示 */
function doForward() {
  const m = actMsg.value
  if (!m || !forwardTo.value.length) return
  const txt =
    m.type === 'image'
      ? '[图片]'
      : m.type === 'file'
        ? `[文件] ${m.fileName ?? ''}`
        : (m.text ?? '')
  const t = nowTime()
  const n = forwardTo.value.length
  for (const s of sessions) {
    if (!forwardTo.value.includes(s.id)) continue
    s.summary = `[转发] ${txt}`
    s.time = t
  }
  forwardOpen.value = false
  forwardTo.value = []
  actMsg.value = null
  showToast({ title: `已转发给 ${n} 个会话`, icon: 'none' })
}

function actRecall() {
  if (!actMsg.value) return
  const id = actMsg.value.id
  msgs.value = msgs.value.filter((m) => m.id !== id)
  actMsg.value = null
  void messageApi.recall(currentId.value, id).catch(() => {})
  showToast({ title: '已撤回', icon: 'none' })
}

function actDelete() {
  if (!actMsg.value) return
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
  plusOpen.value = false
  showToast({ title: `正在打开「${label}」`, icon: 'none' })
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
  max-width: 520rpx;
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
  padding: 18rpx var(--sp-3);
  /* 统一气泡形状（与 Web 端、原型一致）：12px 圆角，靠头像那一角切到 4px（rpx 由 token 换算） */
  border-radius: var(--xf-radius-bubble-notch) var(--xf-radius-bubble) var(--xf-radius-bubble)
    var(--xf-radius-bubble);
  background: var(--bg-card);
  box-shadow: 0 1rpx 4rpx rgba(31, 35, 41, 0.04);
}

.bubble--mine {
  background: var(--c-brand);
  /* 己方：头像在右侧，切角换到右上 */
  border-radius: var(--xf-radius-bubble) var(--xf-radius-bubble-notch) var(--xf-radius-bubble)
    var(--xf-radius-bubble);
}

.bubble--image {
  padding: 6rpx;
  background: var(--bg-card);
  border-radius: var(--xf-radius-bubble);
}

.bubble__txt {
  font-size: var(--fs-14);
  color: var(--t-1);
  line-height: 1.5;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.bubble__txt--mine {
  color: #fff;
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

/* 输入区：按钮 88rpx（44pt）符合触控最小尺寸 */
.composer {
  flex: none;
  display: flex;
  align-items: flex-end;
  gap: var(--sp-2);
  padding: var(--sp-2) var(--sp-3) calc(var(--sp-2) + var(--safe-bottom));
  background: var(--bg-card);
  border-top: 1rpx solid var(--bd-2);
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
