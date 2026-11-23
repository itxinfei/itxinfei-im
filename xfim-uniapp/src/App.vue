<script setup lang="ts">
import { onLaunch } from '@dcloudio/uni-app'
import './styles/global.scss'
import { applyFontScale } from '@/store/font'

/* 字体大小是持久化档位，启动时先落到 :root，避免进设置页才生效 */
onLaunch(() => {
  applyFontScale()
})
</script>

<style>
/* 页面级样式统一放在 styles/global.scss，这里只保留 uni-app 必需的根样式 */
</style>
