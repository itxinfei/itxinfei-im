import { computed, ref, watch, type Ref } from 'vue'

export type SortDir = 'asc' | 'desc'

interface Options<T> {
  /** 每页条数，默认 10 */
  pageSize?: number
  /** 是否分页，false 时 paged 就是 sorted（整表直出，如用户/组织成员表） */
  paging?: boolean
  /** 可排序列：列 key → 取值函数，返回值需为数字或可比较字符串 */
  sorters?: Record<string, (row: T) => number | string>
  /** 初始排序 */
  defaultSort?: { key: string; dir: SortDir }
}

/** "2 分钟前" / "5 小时前" 转分钟数，解析不了的排到最后 */
export function relMinutes(s: string): number {
  const n = parseFloat(s)
  if (Number.isNaN(n)) return 1e9
  if (s.includes('秒') || s.includes('刚刚')) return n / 60
  if (s.includes('分钟')) return n
  if (s.includes('小时')) return n * 60
  if (s.includes('天')) return n * 1440
  return n
}

/** "2.4 MB" / "22 KB" / "1.2 GB" 统一转 MB */
export function sizeToMB(s: string): number {
  const n = parseFloat(s)
  if (Number.isNaN(n)) return 0
  if (/gb/i.test(s)) return n * 1024
  if (/kb/i.test(s)) return n / 1024
  return n
}

/**
 * 表格分页 + 排序。各页用法：
 *   const { page, size, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } =
 *     useTable(filtered, { sorters: { at: (m) => m.at } })
 *
 * 模板里 page / paged / pages 等名字保持不变，原来的 computed 删掉即可。
 * 筛选条件变了（source 引用变化）自动回第 1 页；改每页条数也回第 1 页。
 */
export function useTable<T>(source: Ref<T[]>, opts: Options<T> = {}) {
  const paging = opts.paging !== false
  const size = ref(opts.pageSize ?? 10)
  const page = ref(1)
  const sortKey = ref(opts.defaultSort?.key ?? '')
  const sortDir = ref<SortDir>(opts.defaultSort?.dir ?? 'desc')
  const sizeOptions = [10, 20, 50]

  const sorted = computed(() => {
    const rows = source.value
    const pick = sortKey.value ? opts.sorters?.[sortKey.value] : undefined
    if (!pick) return rows
    const dir = sortDir.value === 'asc' ? 1 : -1
    return [...rows].sort((a, b) => {
      const va = pick(a)
      const vb = pick(b)
      if (typeof va === 'number' && typeof vb === 'number') return (va - vb) * dir
      return String(va).localeCompare(String(vb), 'zh-CN') * dir
    })
  })

  const total = computed(() => sorted.value.length)
  const pages = computed(() => (paging ? Math.max(1, Math.ceil(total.value / size.value)) : 1))
  const paged = computed(() =>
    paging ? sorted.value.slice((page.value - 1) * size.value, page.value * size.value) : sorted.value,
  )

  /** 筛选结果变少时把页码拉回有效范围 */
  watch(pages, (n) => {
    if (page.value > n) page.value = n
  })
  watch(source, () => {
    page.value = 1
  })
  watch(size, () => {
    page.value = 1
  })

  /** 点表头切换排序：同列反向，换列默认降序 */
  function sortBy(key: string) {
    if (!opts.sorters?.[key]) return
    if (sortKey.value === key) sortDir.value = sortDir.value === 'asc' ? 'desc' : 'asc'
    else {
      sortKey.value = key
      sortDir.value = 'desc'
    }
    page.value = 1
  }

  function setSize(n: number) {
    size.value = n
  }

  function setPage(n: number) {
    page.value = Math.min(Math.max(1, n), pages.value)
  }

  return { page, size, sizeOptions, sortKey, sortDir, sorted, total, pages, paged, sortBy, setSize, setPage }
}
