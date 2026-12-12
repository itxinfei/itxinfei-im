import { computed, ref, type Ref } from 'vue'

/**
 * 表格多选。全选只作用于当前页，跨页选中的条目会保留。
 * 传给 rows 的是当前页数据（paged / sorted）。
 */
export function useSelection<T extends { id: string }>(rows: Ref<T[]>) {
  const picked = ref<string[]>([])
  const set = computed(() => new Set(picked.value))
  const count = computed(() => picked.value.length)
  const pageIds = computed(() => rows.value.map((r) => r.id))
  const allOn = computed(() => pageIds.value.length > 0 && pageIds.value.every((id) => set.value.has(id)))
  const partOn = computed(() => !allOn.value && pageIds.value.some((id) => set.value.has(id)))

  function has(id: string) {
    return set.value.has(id)
  }

  function toggle(id: string) {
    picked.value = has(id) ? picked.value.filter((x) => x !== id) : [...picked.value, id]
  }

  function toggleAll() {
    if (allOn.value) {
      const drop = new Set(pageIds.value)
      picked.value = picked.value.filter((id) => !drop.has(id))
    } else {
      picked.value = [...new Set([...picked.value, ...pageIds.value])]
    }
  }

  function clear() {
    picked.value = []
  }

  return { picked, count, allOn, partOn, has, toggle, toggleAll, clear }
}
