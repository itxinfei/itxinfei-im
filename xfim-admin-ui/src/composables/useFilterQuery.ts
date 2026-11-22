import { watch, type Ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

type Model = Record<string, Ref<string>>

interface Options {
  /** 各字段的默认值，未声明的 q 默认 ''，其余默认 'all' */
  defaults?: Record<string, string>
}

/**
 * 把筛选控件的值双向同步到路由 query，刷新、分享、从其他页面带参跳转都不会丢。
 *   const { kw, type, status } = ...
 *   useFilterQuery({ q: kw, type, status })
 *
 * 默认值（''/'all'）不写进 URL，地址栏只保留真正生效的筛选。
 */
export function useFilterQuery(model: Model, opts: Options = {}) {
  const route = useRoute()
  const router = useRouter()

  const def = (k: string) => opts.defaults?.[k] ?? (k === 'q' ? '' : 'all')

  // 首屏：URL -> 控件
  Object.keys(model).forEach((k) => {
    const v = route.query[k]
    const s = typeof v === 'string' ? v : ''
    if (s && s !== model[k].value) model[k].value = s
  })

  // 控件 -> URL（replace 不污染历史记录）
  watch(
    () => Object.keys(model).map((k) => model[k].value),
    () => {
      const query: Record<string, string> = {}
      Object.entries(route.query).forEach(([k, v]) => {
        if (typeof v === 'string' && !(k in model)) query[k] = v
      })
      Object.keys(model).forEach((k) => {
        const v = model[k].value
        if (v !== def(k) && v !== '') query[k] = v
      })
      router.replace({ query })
    },
  )

  // URL -> 控件（外部跳转带参、手动改地址）
  watch(
    () => ({ ...route.query }),
    (q) => {
      Object.keys(model).forEach((k) => {
        const v = typeof q[k] === 'string' ? (q[k] as string) : ''
        const next = v || def(k)
        if (next !== model[k].value) model[k].value = next
      })
    },
  )
}
