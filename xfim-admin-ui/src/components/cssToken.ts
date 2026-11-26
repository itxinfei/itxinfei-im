/**
 * 读设计令牌的最终值。
 * 图表用 canvas 画，`var(--xf-*)` 在 canvas 里是无效字符串，只能在运行时把令牌取成实色再传。
 * 取不到时回退到给定默认值，避免图表直接没有颜色。
 */
export function cssToken(name: string, fallback = '#1b7dff'): string {
  if (typeof document === 'undefined') return fallback
  const v = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
  return v || fallback
}
