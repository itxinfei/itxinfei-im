<script setup lang="ts">
import { onLaunch } from '@dcloudio/uni-app'
import './styles/global.scss'
import { applyFontScale } from '@/store/font'
import { getToken, setToken, USE_MOCK } from '@/api'

/* 字体大小是持久化档位，启动时先落到 :root，避免进设置页才生效 */
onLaunch(() => {
  applyFontScale()

  /* mock 模式视为已登录，前端自测不必走登录页；
     接真实后端（VITE_USE_MOCK=false）时没有 token 才拦到登录页 */
  if (USE_MOCK) {
    if (!getToken()) setToken('mock-token')
    return
  }
  if (!getToken()) {
    uni.reLaunch({ url: '/pages/login/login' })
  }
})
</script>

<style>
/* 页面级样式统一放在 styles/global.scss，这里只保留 uni-app 必需的根样式 */
</style>
