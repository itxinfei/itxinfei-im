<script setup lang="ts">
import { onLaunch } from '@dcloudio/uni-app'
import './styles/global.scss'
import { applyFontScale } from '@/store/font'
import { getToken, setToken, USE_MOCK } from '@/api'
import { loadSessions } from '@/store/im'
import { loadDepts } from '@/store/org'
import { loadDings } from '@/store/ding'
import { loadNotices } from '@/store/notice'
import { loadMe } from '@/store/me'
import { loadApps } from '@/store/catalog'

/* 字体大小是持久化档位，启动时先落到 :root，避免进设置页才生效 */
onLaunch(() => {
  applyFontScale()

  /* mock 模式视为已登录，前端自测不必走登录页；
     接真实后端（VITE_USE_MOCK=false）时没有 token 才拦到登录页 */
  let ready: Promise<unknown>
  if (USE_MOCK) {
    if (!getToken()) setToken('mock-token')
    ready = Promise.resolve()
  } else if (!getToken()) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  } else {
    ready = Promise.resolve()
  }

  /* 首屏先用本地种子，接口回来再整体替换；任何一路失败都不阻塞其它路 */
  void ready.then(() =>
    Promise.all([loadMe(), loadSessions(), loadDepts(), loadDings(), loadNotices(), loadApps()]),
  )
})
</script>

<style>
/* 页面级样式统一放在 styles/global.scss，这里只保留 uni-app 必需的根样式 */
</style>
