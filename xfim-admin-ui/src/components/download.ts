/** 前端直接落文件，不需要绕后端；换成真导出接口时删掉这里即可 */
export function downloadText(filename: string, text: string, mime = 'text/plain;charset=utf-8') {
  saveBlob(filename, new Blob([text], { type: mime }))
}

/** 把后端返回的二进制落到本地 */
export function saveBlob(filename: string, blob: Blob) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1200)
}

export function exportCsv(filename: string, headers: string[], rows: (string | number)[][]) {
  const csv = [headers, ...rows].map((r) => r.map((x) => `"${String(x).replace(/"/g, '""')}"`).join(',')).join('\n')
  // 加 BOM，Excel 打开中文才不乱码
  downloadText(filename, '\ufeff' + csv, 'text/csv;charset=utf-8')
}

export async function copy(text: string): Promise<boolean> {
  try {
    await navigator.clipboard.writeText(text)
    return true
  } catch {
    return false
  }
}
