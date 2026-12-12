<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>云盘与文件</h1>
      </div>
      <div class="pg-head__act">
        <button class="btn btn--ghost" :disabled="!expiredCount" @click="cleanExpired"><XIcon name="refresh" :size="15" /> 清理过期文件{{ expiredCount ? ` (${expiredCount})` : "" }}</button>
        <button class="btn btn--primary" @click="openUpload"><XIcon name="upload" :size="15" color="var(--xf-text-inverse)" /> 上传文件</button>
      </div>
    </header>

    <section class="stats">
      <div v-for="s in fileStats" :key="s.label" class="mini" :class="`is-${s.tone}`">
        <span class="mini__ic"><XIcon :name="s.icon" :size="16" color="var(--xf-text-inverse)" /></span>
        <div class="mini__body">
          <span class="mini__label">{{ s.label }}</span>
          <b class="mini__val">{{ s.value }}</b>
          <span class="mini__note">{{ s.note }}</span>
        </div>
      </div>
    </section>

    <div class="card toolbar">
      <label class="search">
        <XIcon name="search" :size="16" color="var(--t-4)" />
        <input v-model="kw" placeholder="搜索文件名 / 上传人 / 文件 ID" />
      </label>

      <div class="tabs">
        <button v-for="t in typeTabs" :key="t.key" :class="{ 'is-on': type === t.key }" @click="type = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ countType(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <div class="chips">
        <button v-for="p in placeChips" :key="p.key" :class="{ 'is-on': place === p.key }" @click="place = p.key">
          {{ p.label }}
        </button>
      </div>
    </div>

    <div class="card">
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="files-tbl-cap">
      <table class="table">
        <caption id="files-tbl-cap" class="sr-only">文件列表</caption>
        <thead>
          <tr>
            <th class="w-id">文件 ID</th>
            <th>文件名</th>
            <th class="w-where">所属</th>
            <th class="w-by">上传人</th>
            <SortTh cls="w-size" label="大小" k="size" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('size')" />
            <th class="w-type">类型</th>
            <SortTh cls="w-at" label="上传时间" k="at" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('at')" />
            <th class="w-st">状态</th>
            <th class="w-act">操作</th>
          </tr>
        </thead>
        <tbody>
                    <tr v-if="loading">
            <td colspan="9">
              <div class="loading" role="status">加载中…</div>
            </td>
          </tr>
          <tr v-else-if="failed">
            <td colspan="9">
              <div class="empty">
                <XIcon name="alert" :size="30" color="var(--t-4)" />
                <p>没取到数据</p>
                <button class="btn btn--sm btn--ghost" @click="load">重试</button>
              </div>
            </td>
          </tr><tr v-for="f in paged" :key="f.id" @click="open(f)">
            <td class="mono muted">{{ f.id }}</td>
            <td>
              <div class="fname">
                <span class="fic" :class="`is-${f.type}`">
                  <XIcon :name="typeIcon(f.type)" :size="15" :color="typeColor(f.type)" />
                </span>
                <span class="fname__t">{{ f.name }}</span>
              </div>
            </td>
            <td class="muted w-where"><span class="ell">{{ f.where }}</span></td>
            <td class="muted">{{ f.by }}</td>
            <td class="mono muted num">{{ f.size }}</td>
            <td class="muted w-type">{{ typeText(f.type) }}</td>
            <td class="mono muted">{{ f.at.slice(5, 16) }}</td>
            <td><span class="status" :class="`is-${f.status}`"><i />{{ statusText(f.status) }}</span></td>
            <td>
              <div class="acts">
                <button class="linkbtn" @click.stop="open(f)">详情</button>
                <button class="linkbtn is-muted" @click.stop><XIcon name="more" :size="14" /></button>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && !failed && !paged.length">
            <td colspan="9">
              <div class="empty">
                <XIcon name="folder" :size="30" color="var(--t-4)" />
                <p>没有匹配的文件</p>
                <button class="btn btn--sm btn--ghost" @click="reset">清空筛选</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" @size="setSize" @page="setPage" />
    </div>

    <XDrawer v-model="upDrawer" title="上传文件" :width="480">
      <input ref="pickEl" type="file" class="up__input" @change="onPick" />

      <div v-if="!upFile" class="updrop" @click="pickEl?.click()">
        <XIcon name="upload" :size="26" color="var(--t-3)" />
        <b>点这里选文件</b>
        <span>单个文件不超过 200 MB</span>
      </div>

      <template v-else>
        <div class="upfile">
          <span class="upfile__ic"><XIcon :name="typeIcon(upType)" :size="16" :color="typeColor(upType)" /></span>
          <div class="upfile__t">
            <b>{{ upFile.name }}</b>
            <span>{{ fmtSize(upFile.size) }} · {{ typeText(upType) }}</span>
          </div>
          <button class="linkbtn" @click="pickEl?.click()">重选</button>
        </div>

        <div class="upbar" v-if="upPct > 0">
          <div class="upbar__track"><i :style="{ width: upPct + '%' }" /></div>
          <span>{{ upPct }}%</span>
        </div>

        <label class="up__fm">
          <span class="up__lb">存到</span>
          <div class="sel">
            <select v-model="upWhere" class="field">
              <option value="personal">个人空间</option>
              <option value="group">群组空间</option>
            </select>
            <XIcon name="chevronDown" :size="14" color="var(--t-3)" class="sel__ic" />
          </div>
        </label>

        <label v-if="upWhere === 'group'" class="up__fm">
          <span class="up__lb">群组</span>
          <div class="sel">
            <select v-model="upGroupId" class="field">
              <option value="">选一个群</option>
              <option v-for="g in groupOpts" :key="g.id" :value="g.id">{{ g.name }}</option>
            </select>
            <XIcon name="chevronDown" :size="14" color="var(--t-3)" class="sel__ic" />
          </div>
        </label>
      </template>

      <template #footer>
        <button class="btn btn--ghost" @click="closeUpload">取消</button>
        <span class="grow" />
        <button class="btn btn--primary" :disabled="upBusy || !upFile" @click="doUpload">
          {{ upBusy ? '上传中…' : '开始上传' }}
        </button>
      </template>
    </XDrawer>

    <XDrawer v-model="drawer" title="文件详情" :subtitle="cur ? cur.id : ''" :width="500">
      <div v-if="cur" class="det">
        <div class="fcard">
          <span class="fic fic--lg" :class="`is-${cur.type}`">
            <XIcon :name="typeIcon(cur.type)" :size="24" :color="typeColor(cur.type)" />
          </span>
          <div class="fcard__meta">
            <b>{{ cur.name }}</b>
            <div class="fcard__tags">
              <span class="tag tag--neutral">{{ cur.size }}</span>
              <span class="tag tag--neutral">{{ typeText(cur.type) }}</span>
              <span class="status" :class="`is-${cur.status}`"><i />{{ statusText(cur.status) }}</span>
            </div>
          </div>
        </div>

        <ul class="kv">
          <li><span>文件 ID</span><b class="mono">{{ cur.id }}</b></li>
          <li><span>所属</span><b>{{ cur.where }}</b></li>
          <li><span>上传人</span><b>{{ cur.by }}</b></li>
          <li><span>上传时间</span><b class="mono">{{ cur.at }}</b></li>
          <li class="kv__wide"><span>存储路径</span><b class="mono">{{ cur.path }}</b></li>
          <li class="kv__wide"><span>文件校验</span><b class="mono">MD5 {{ cur.md5 }}</b></li>
        </ul>

        <section class="blk">
          <div class="blk__head">
            <h4>访问记录</h4>
            <span class="blk__sub">近 7 天 4 次</span>
          </div>
          <ul class="log">
            <li v-for="(l, i) in accessLog" :key="i">
              <span class="log__ic"><XIcon :name="l.icon" :size="14" color="var(--t-3)" /></span>
              <span class="log__t">{{ l.who }} {{ l.what }}</span>
              <i>{{ l.at }}</i>
            </li>
          </ul>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>生命周期</h4>
          </div>
          <div class="life">
            <span class="life__k">保留策略</span>
            <span class="life__v">最后访问后 90 天自动回收</span>
            <span class="life__k">剩余</span>
            <span class="life__v" :class="{ 'is-warn': cur.status !== 'normal' }">
              {{ cur.status === 'normal' ? '68 天' : cur.status === 'expired' ? '已过期，待清理' : '已删除，待回收' }}
            </span>
          </div>
        </section>
      </div>

      <template #footer>
        <button class="btn btn--ghost" :disabled="dlBusy" @click="downloadFile"><XIcon name="download" :size="14" /> {{ dlBusy ? '下载中…' : '下载' }}</button>
        <span class="grow" />
        <button class="btn btn--ghost" @click="shareFile">生成分享链接</button>
        <button class="btn btn--ghost is-danger" :disabled="cur?.status === 'deleted'" @click="dialog = true">删除文件</button>
      </template>
    </XDrawer>

    <XDialog
      v-model="dialog"
      tone="danger"
      :title="cur ? `删除「${cur.name}」？` : '删除该文件？'"
      desc="删除后文件进入回收站，保留 30 天后彻底清除，期间群成员无法再下载。"
      confirm-text="确认删除"
      @confirm="removeFile"
    />
  </div>
</template>

<script setup lang="ts">
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable, sizeToMB } from '@/composables/useTable'
import Pager from '@/components/Pager.vue'
import SortTh from '@/components/SortTh.vue'
import { computed, onMounted, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XDrawer from '@/components/XDrawer.vue'
import XDialog from '@/components/XDialog.vue'
import { toast } from '@/components/toast'
import { copy, saveBlob } from '@/components/download'
import { files } from '@/mock'
import { fileApi, groupApi } from '@/api'

const kw = ref('')
const type = ref('all')
const place = ref('all')

/** 本地副本：删除后状态即时变更；接后端时改为重新拉取 */
const list = ref<(typeof files)[number][]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = (await fileApi.list()) as (typeof files)[number][]
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)

const expiredCount = computed(() => list.value.filter((f) => f.status === 'expired').length)

async function cleanExpired() {
  const n = expiredCount.value
  if (!n) {
    toast('当前没有过期文件', 'info')
    return
  }
  try {
    const { cleaned } = await fileApi.cleanExpired()
    list.value.forEach((f) => {
      if (f.status === 'expired') f.status = 'deleted'
    })
    toast(`已清理 ${cleaned} 个过期文件，可在回收站恢复`, 'success')
  } catch (e) {
    toast((e as Error).message || '清理失败，稍后再试', 'danger')
  }
}

/** 四张指标卡全部按当前列表算，上传或清理后立刻变 */
const fileStats = computed(() => {
  const bytes = list.value.reduce((a, f) => a + sizeToMB(f.size) * 1024 * 1024, 0)
  const gb = bytes / 1024 / 1024 / 1024
  const total = list.value.length
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  const today = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
  const month = today.slice(0, 7)
  const todayUp = list.value.filter((f) => f.at.startsWith(today)).length
  const monthNew = list.value.filter((f) => f.at.startsWith(month)).length
  const expired = list.value.filter((f) => f.status === 'expired').length
  const usage = gb >= 1 ? `${gb.toFixed(2)} GB` : `${Math.round(bytes / 1024 / 1024)} MB`
  return [
    { label: '存储用量', value: usage, note: `共 ${total} 个文件`, icon: 'layers', tone: 'brand' },
    { label: '文件总数', value: String(total), note: `本月 ${monthNew} 个`, icon: 'file', tone: 'success' },
    { label: '今日上传', value: String(todayUp), note: '今天传上来的', icon: 'upload', tone: 'warn' },
    { label: '即将过期', value: String(expired), note: '90 天未访问', icon: 'clock', tone: 'danger' },
  ]
})

const typeTabs = [
  { key: 'all', label: '全部' },
  { key: 'doc', label: '文档' },
  { key: 'img', label: '图片' },
  { key: 'video', label: '视频' },
  { key: 'zip', label: '压缩包' },
  { key: 'other', label: '其它' },
]

const placeChips = [
  { key: 'all', label: '全部位置' },
  { key: 'personal', label: '个人空间' },
  { key: 'group', label: '群组空间' },
]

function countType(k: string) {
  return k === 'all' ? list.value.length : list.value.filter((f) => f.type === k).length
}

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, type, place })

const filtered = computed(() =>
  list.value.filter((f) => {
    const okT = type.value === 'all' || f.type === type.value
    const okP =
      place.value === 'all' ||
      (place.value === 'personal' ? f.where === '个人空间' : f.where.startsWith('群'))
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || f.name.toLowerCase().includes(q) || f.by.toLowerCase().includes(q) || f.id.toLowerCase().includes(q)
    return okT && okP && okQ
  }),
)

/** 分页与排序交给 useTable，筛选条件变化自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { at: (f) => f.at, size: (f) => sizeToMB(f.size) },
})
function reset() {
  kw.value = ''
  type.value = 'all'
  place.value = 'all'
  page.value = 1
}

function typeText(t: string) {
  return { doc: '文档', img: '图片', video: '视频', zip: '压缩包', other: '其它' }[t] ?? t
}
function typeIcon(t: string) {
  return { doc: 'file', img: 'eye', video: 'video', zip: 'folder', other: 'file' }[t] ?? 'file'
}
function typeColor(t: string) {
  return { doc: 'var(--xf-brand)', img: 'var(--xf-cyan)', video: 'var(--xf-purple)', zip: 'var(--xf-warning)', other: 'var(--xf-text-secondary)' }[t] ?? 'var(--xf-text-secondary)'
}
function statusText(s: string) {
  return { normal: '正常', deleted: '已删除', expired: '已过期' }[s] ?? s
}

/* ---------- 详情抽屉 ---------- */
const drawer = ref(false)
const dialog = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((f) => f.id === curId.value) ?? null)

function open(f: { id: string }) {
  curId.value = f.id
  drawer.value = true
}

const LOGS = [
  { icon: 'download', what: '下载了该文件', at: '今天 10:32', who: '张启明' },
  { icon: 'eye', what: '在线预览了该文件', at: '今天 09:14', who: '李雯' },
  { icon: 'mail', what: '生成了分享链接（7 天有效）', at: '昨天 17:20', who: '王琳' },
  { icon: 'download', what: '下载了该文件', at: '11-20 15:08', who: '孙皓' },
]

const accessLog = computed(() => {
  const f = cur.value
  if (!f) return LOGS
  const pool = ['张启明', '李雯', '王琳', '孙皓', '何雨']
  const seed = Number(f.id.slice(-1)) || 1
  return LOGS.map((l, i) => ({ ...l, who: pool[(seed + i) % pool.length] }))
})

async function removeFile() {
  const f = cur.value
  if (!f) return
  try {
    await fileApi.remove(f.id)
    f.status = 'deleted'
    dialog.value = false
    toast(`已删除「${f.name}」，可在回收站恢复`, 'danger')
  } catch (e) {
    dialog.value = false
    toast((e as Error).message || '删除失败，稍后再试', 'danger')
  }
}

async function shareFile() {
  const f = cur.value
  if (!f) return
  try {
    const { url, expireAt } = await fileApi.share(f.id)
    const code = url.split('/').pop() ?? ''
    const ok = await copy(url)
    toast(
      ok ? `分享链接已复制，${expireAt} 失效：/s/${code}` : `浏览器没给剪贴板权限，手动复制：${url}`,
      ok ? 'success' : 'warn',
    )
  } catch (e) {
    toast((e as Error).message || '生成链接失败，稍后再试', 'danger')
  }
}

/* ---------- 下载 ---------- */
const dlBusy = ref(false)

async function downloadFile() {
  const f = cur.value
  if (!f || dlBusy.value) return
  dlBusy.value = true
  try {
    const blob = await fileApi.download(f.id)
    saveBlob(f.name, blob)
    toast(`已下载「${f.name}」`, 'success')
  } catch (e) {
    toast((e as Error).message || '下载失败，稍后再试', 'danger')
  } finally {
    dlBusy.value = false
  }
}

/* ---------- 上传 ---------- */
const upDrawer = ref(false)
const pickEl = ref<HTMLInputElement | null>(null)
const upFile = ref<{ name: string; size: number; raw: File } | null>(null)
const upWhere = ref('personal')
const upGroupId = ref('')
const upBusy = ref(false)
const upPct = ref(0)
const groupOpts = ref<{ id: string; name: string }[]>([])

const upType = computed(() => {
  const name = upFile.value?.name ?? ''
  const ext = (name.split('.').pop() || '').toLowerCase()
  if (['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'pdf', 'md', 'txt'].includes(ext)) return 'doc'
  if (['png', 'jpg', 'jpeg', 'gif', 'webp', 'svg'].includes(ext)) return 'img'
  if (['mp4', 'mov', 'avi', 'mkv'].includes(ext)) return 'video'
  if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) return 'zip'
  return 'other'
})

function fmtSize(bytes: number) {
  if (bytes >= 1024 * 1024 * 1024) return `${(bytes / 1024 / 1024 / 1024).toFixed(1)} GB`
  if (bytes >= 1024 * 1024) return `${(bytes / 1024 / 1024).toFixed(1)} MB`
  return `${Math.max(1, Math.round(bytes / 1024))} KB`
}

async function openUpload() {
  upFile.value = null
  upWhere.value = 'personal'
  upGroupId.value = ''
  upPct.value = 0
  upDrawer.value = true
  if (!groupOpts.value.length) {
    try {
      const rows = (await groupApi.list()) as { id: string; name: string }[]
      groupOpts.value = rows.map((g) => ({ id: g.id, name: g.name }))
    } catch {
      groupOpts.value = []
    }
  }
}

function closeUpload() {
  upDrawer.value = false
  upFile.value = null
  upPct.value = 0
}

function onPick(e: Event) {
  const el = e.target as HTMLInputElement
  const f = el.files?.[0]
  if (!f) return
  upFile.value = { name: f.name, size: f.size, raw: f }
  upPct.value = 0
  el.value = ''
}

async function doUpload() {
  const f = upFile.value
  if (!f || upBusy.value) return
  if (upWhere.value === 'group' && !upGroupId.value) {
    toast('先选一个群', 'warn')
    return
  }
  upBusy.value = true
  upPct.value = 0
  try {
    await fileApi.upload(f, { where: upWhere.value, groupId: upGroupId.value || undefined }, (p) => (upPct.value = p))
    await load()
    upDrawer.value = false
    upFile.value = null
    upPct.value = 0
    toast(`已上传「${f.name}」`, 'success')
  } catch (e) {
    toast((e as Error).message || '上传失败，稍后再试', 'danger')
  } finally {
    upBusy.value = false
  }
}
</script>

<style scoped>
.wrap {
  padding: var(--sp-4) var(--sp-4) var(--sp-6);
  max-width: var(--w-page);
  width: 100%;
  margin: 0 auto;
}

.pg-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-4);
  padding: var(--sp-2) 0 var(--sp-3);
}

.pg-head h1 {
  font-size: var(--fs-6);
  font-weight: 650;
  letter-spacing: -0.4px;
  color: var(--t-1);
}

.pg-head__act {
  display: flex;
  gap: 10px;
  flex: none;
}

/* ---------- 工具栏 ---------- */
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px var(--sp-3);
  margin-bottom: var(--sp-3);
}

.search {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  width: 288px;
  flex: none;
  padding: 0 10px;
  border-radius: 10px;
  background: var(--bg-soft);
  border: 1px solid transparent;
  transition: background 0.2s, border-color 0.2s, box-shadow 0.2s;
}

.search:focus-within {
  background: var(--xf-bg-card);
  border-color: color-mix(in srgb, var(--xf-brand) 40%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-brand) 10%, transparent);
}

.search input {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  color: var(--t-1);
}

.tabs {
  display: flex;
  gap: 4px;
  padding: 3px;
  border-radius: 10px;
  background: var(--bg-soft);
}

.tabs button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 10px;
  border-radius: 8px;
  font-size: var(--fs-2);
  color: var(--t-3);
  cursor: pointer;
  transition: background 0.18s, color 0.18s, box-shadow 0.18s;
}

.tabs button:hover {
  color: var(--t-1);
}

.tabs button.is-on {
  background: var(--xf-bg-card);
  color: var(--t-1);
  font-weight: 600;
  box-shadow: var(--sd-1);
}

.tabs__n {
  font-size: 11px;
  color: var(--t-4);
  font-variant-numeric: tabular-nums;
}

.tabs button.is-on .tabs__n {
  color: var(--c-brand);
}

.grow {
  flex: 1;
}

.chips {
  display: flex;
  gap: 6px;
  flex: none;
}

.chips button {
  height: 28px;
  padding: 0 10px;
  border-radius: 8px;
  border: 1px solid var(--bd-1);
  font-size: var(--fs-1);
  color: var(--t-3);
  background: var(--xf-bg-card);
  cursor: pointer;
  transition: color 0.16s, border-color 0.16s, background 0.16s;
}

.chips button:hover {
  color: var(--t-1);
}

.chips button.is-on {
  color: var(--c-brand-600);
  border-color: var(--line-brand);
  background: var(--c-brand-50);
  font-weight: 600;
}

/* ---------- 表格 ---------- */
.mono {
  font-variant-numeric: tabular-nums;
}

.muted {
  color: var(--t-3);
}

.fname {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.fname__t {
  min-width: 0;
  max-width: 300px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--t-1);
  font-weight: 550;
}

.fic {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  width: 30px;
  height: 30px;
  border-radius: 8px;
}

.fic--lg {
  width: 56px;
  height: 56px;
  border-radius: 12px;
}

.fic.is-doc { background: var(--c-brand-50); }
.fic.is-img { background: var(--xf-cyan-light); }
.fic.is-video { background: var(--xf-purple-light); }
.fic.is-zip { background: var(--c-warn-50); }
.fic.is-other { background: var(--bg-soft); }

.ell {
  display: block;
  max-width: 190px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-2);
  color: var(--t-2);
}

.status i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.status.is-normal i { background: var(--c-success); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-3) 12%, transparent); }
.status.is-deleted i { background: var(--t-4); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-text-secondary) 12%, transparent); }
.status.is-expired i { background: var(--c-warn); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-4) 12%, transparent); }

.acts {
  display: flex;
  gap: 2px;
}

.linkbtn {
  font-size: var(--fs-2);
  color: var(--c-brand);
  cursor: pointer;
  padding: 2px 5px;
  border-radius: 6px;
  background: none;
}

.linkbtn:hover {
  background: color-mix(in srgb, var(--xf-brand) 8%, transparent);
}

.linkbtn.is-muted {
  color: var(--t-3);
}

.linkbtn.is-muted:hover {
  background: var(--bg-soft);
  color: var(--t-1);
}

.ibtn {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--t-3);
  cursor: pointer;
}

.ibtn:hover:not(:disabled) {
  background: var(--bg-soft);
}

.ibtn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

.pager {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 12px var(--sp-3);
  border-top: 1px solid var(--bd-2);
  font-size: var(--fs-2);
}

.pg {
  min-width: 30px;
  height: 30px;
  padding: 0 6px;
  border-radius: 8px;
  font-size: var(--fs-2);
  color: var(--t-2);
  cursor: pointer;
}

.pg:hover {
  background: var(--bg-soft);
}

.pg.is-on {
  background: var(--c-brand);
  color: var(--xf-text-inverse);
  font-weight: 600;
  box-shadow: var(--sd-brand);
}

tr {
  cursor: pointer;
}

.table th,
.table td {
  white-space: nowrap;
}

.w-id { width: 132px; }
.w-where { width: 200px; }
.w-by { width: 84px; }
.w-size { width: 84px; }
.w-type { width: 76px; }
.w-at { width: 108px; }
.w-st { width: 96px; }
.w-act { width: 92px; }

/* 大小是数值列，表头跟着数字一起靠右 */
.table th.w-size {
  text-align: right;
}

/* ---------- 抽屉 ---------- */
.fcard {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: var(--sp-3);
  border-radius: var(--r-3);
  background: var(--bg-soft);
  border: 1px solid var(--bd-2);
}

.fcard__meta {
  min-width: 0;
}

.fcard__meta b {
  display: block;
  font-size: var(--fs-4);
  font-weight: 650;
  line-height: 1.4;
  color: var(--t-1);
  word-break: break-all;
}

.fcard__tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
}

.kv {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  margin-top: var(--sp-4);
  background: var(--bd-2);
  border: 1px solid var(--bd-2);
  border-radius: var(--r-2);
  overflow: hidden;
}

.kv li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 11px 14px;
  background: var(--xf-bg-card);
  font-size: var(--fs-2);
}

.kv li span {
  color: var(--t-3);
  flex: none;
}

.kv li b {
  color: var(--t-1);
  font-weight: 550;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kv__wide {
  grid-column: 1 / -1;
}

.kv li b.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: var(--fs-1);
  letter-spacing: 0.3px;
  color: var(--t-2);
  white-space: normal;
  overflow-wrap: anywhere;
}

.blk {
  margin-top: var(--sp-4);
}

.blk__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}

.blk__head h4 {
  font-size: var(--fs-3);
  font-weight: 600;
  color: var(--t-1);
}

.blk__sub {
  font-size: var(--fs-1);
  color: var(--t-4);
}

.log {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.log li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  border-radius: 9px;
}

.log li:hover {
  background: var(--bg-soft);
}

.log__ic {
  width: 26px;
  height: 26px;
  flex: none;
  border-radius: 7px;
  background: var(--bg-soft);
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.log__t {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  color: var(--t-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.log i {
  flex: none;
  font-style: normal;
  font-size: 11px;
  color: var(--t-4);
}

.life {
  display: grid;
  grid-template-columns: 84px 1fr;
  gap: 1px;
  background: var(--bd-2);
  border: 1px solid var(--bd-2);
  border-radius: var(--r-2);
  overflow: hidden;
}

.life > span {
  background: var(--xf-bg-card);
  padding: 11px 14px;
  font-size: var(--fs-2);
}

.life__k {
  color: var(--t-3);
}

.life__v {
  color: var(--t-1);
  font-weight: 550;
  text-align: right;
}

.life__v.is-warn {
  color: var(--c-warn);
}

.btn.is-danger {
  color: var(--c-danger);
  border-color: var(--line-danger);
  background: var(--xf-bg-card);
}

.btn.is-danger:hover:not(:disabled) {
  background: var(--c-danger-50);
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* ---------- 上传 ---------- */
.up__input {
  display: none;
}

.updrop {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 36px 20px;
  border: 1px dashed var(--bd-1);
  border-radius: var(--r-3);
  background: var(--bg-brand-ghost);
  cursor: pointer;
  transition: all 0.16s;
}

.updrop:hover {
  border-color: var(--c-brand-300);
  background: var(--c-brand-50);
}

.updrop b {
  font-size: var(--fs-3);
  font-weight: 600;
  color: var(--t-1);
}

.updrop span {
  font-size: var(--fs-1);
  color: var(--t-3);
}

.upfile {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border: 1px solid var(--bd-1);
  border-radius: var(--r-2);
}

.upfile__ic {
  width: 34px;
  height: 34px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--r-1);
  background: var(--bg-soft);
}

.upfile__t {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.upfile__t b {
  font-size: var(--fs-3);
  font-weight: 600;
  color: var(--t-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.upfile__t span {
  font-size: var(--fs-1);
  color: var(--t-3);
}

.upbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
}

.upbar__track {
  flex: 1;
  height: 6px;
  border-radius: var(--r-full);
  background: var(--bg-soft);
  overflow: hidden;
}

.upbar__track i {
  display: block;
  height: 100%;
  background: var(--c-brand);
  transition: width 0.2s;
}

.upbar span {
  min-width: 34px;
  flex: none;
  font-size: var(--fs-1);
  color: var(--t-2);
  text-align: right;
}

.up__fm {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-top: 18px;
}

.up__lb {
  font-size: var(--fs-2);
  font-weight: 500;
  color: var(--t-2);
}

.sel {
  position: relative;
}

.sel .field {
  width: 100%;
  appearance: none;
  padding-right: 30px;
  cursor: pointer;
}

.sel__ic {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  pointer-events: none;
}

/* 文件表列数多，1367–1400 这段侧栏已回到 248px、表格区只剩 1069–1101px，
   固定列宽会把状态/操作推出屏幕外。类型先收（文件名左侧图标已表意），
   1400 以内都保持收起；所属在 1150 以下再收（详情抽屉里有完整路径）。 */
@media (max-width: 1400px) {
  .table .w-type {
    display: none;
  }
}

@media (max-width: 1150px) {
  .table .w-where {
    display: none;
  }
}
</style>
