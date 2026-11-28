# xfim 设计规范（四端统一）

本文件是 xfim 四个前端工程（`xfim-web` 桌面网页端、`xfim-uniapp` H5/小程序端、`xfim-admin-ui` 管理端、`prototype` 静态原型）的**唯一视觉准绳**。

## 0. 唯一真源

- 数据源：`design/tokens.json`（颜色 / 间距 / 圆角 / 字号 / 行高 / 字重 / 阴影 / 尺寸 / 动效 / 字体 / 层级）
- 生成器：`design/sync-tokens.ps1`
- 命令：`pwsh -NoLogo -File design\sync-tokens.ps1`
- 产物（**禁止手改**，改 json → 重跑脚本）：
  - `xfim-web/src/styles/xfim-tokens.css`（px）
  - `xfim-admin-ui/src/styles/xfim-tokens.css`（px）
  - `prototype/xfim-tokens.css`（px）
  - `xfim-uniapp/src/styles/xfim-tokens.scss`（rpx，1px = 2rpx）

统一族名 `--xf-*`。各端历史命名保留为**别名**指向 `--xf-*`（`--dt-*` / `--c-*` / `--t-*` / `--bg-*` / `--bd-*`），页面无需改动。

## 1. 色彩

| 语义 | token | 值 |
| --- | --- | --- |
| 品牌主色 | `--xf-brand` | `#1b7dff` |
| 品牌悬浮 / 按下 | `--xf-brand-hover` / `--xf-brand-active` | `#4a95ff` / `#1366d9` |
| 品牌浅底 | `--xf-brand-light` | `#eaf2ff` |
| 成功 | `--xf-success` | `#00b42a` |
| 警告 | `--xf-warning` | `#ff7d00` |
| 危险 | `--xf-danger` | `#f53f3f` |
| 主文本 / 常规 / 次要 / 弱化 | `--xf-text-primary` / `regular` / `secondary` / `tertiary` | `#1f2329` / `#4e5969` / `#86909c` / `#c9cdd4` |
| 页面底 / 面板 / 浅底卡 / 卡片 | `--xf-bg-body` / `panel` / `soft` / `card` | `#f5f6f7` / `#ffffff` / `#f7f8fa` / `#ffffff` |
| 描边 / 弱描边 | `--xf-border` / `border-light` | `#e5e6eb` / `#f2f3f5` |

规则：

1. 页面里**禁止**写颜色字面值（`#1b7dff`、`rgba(0,0,0,.36)` 遮罩除外，遮罩属叠加层可用半透明黑）。一律 `var(--xf-*)`。
2. 业务前台（web / uniapp）头像：优先真实照片。个人圆形，没有照片回退 `--xf-bg-hover` 中性底 + 深灰人像剪影；群 / 组织用 2×2 成员头像拼图方形，没有成员图才回退 `--xf-brand-light` 品牌浅底 + 群首字；系统账号用品牌蓝方形 + 白色图标。禁止按名字生成 8 色哈希底。管理后台存量 8 色暂留，迁移时按同一套收口。
3. 禁渐变文字、紫蓝渐变按钮、毛玻璃、左侧彩色竖条当强调、emoji 当图标。

## 2. 间距（12 / 36 节奏）

`--xf-space-1..8` = `4 / 8 / 12 / 16 / 24 / 32 / 36 / 48` px。移动端按 2 倍 rpx 换算（`8 / 16 / 24 / 32 / 48 / 64 / 72 / 96` rpx）。

- 区块之间用 `space-5`(24) / `space-6`(32)；行内元素用 `space-2`(8) / `space-3`(12)；控件内边距用 `space-3`(12)。
- 36px 档（`space-7`）专用于**首屏主区块间距**与**列表行高倍数**，不要拿 40 顶替。

## 3. 圆角

`--xf-radius-sm|md|lg|xl|2xl|bubble|bubble-notch|full` = `4 / 6 / 8 / 12 / 16 / 12 / 4 / 9999` px。

- 卡片、面板：`lg`(8) 或 `xl`(12)；输入框、按钮：`md`(6)；标签徽章：`sm`(4)。
- 同一页面圆角档不超过 3 种，不要所有元素同一圆角。

## 4. 字号 / 行高

`--xf-fs-xs|sm|base|md|lg|xl|2xl` = `12 / 13 / 14 / 16 / 18 / 20 / 24` px。正文 `base`(14)，辅助 `xs`(12)，标题 `lg`(18) 起。

移动端字号带 `--fs-scale` 倍率（用户可调大字体），`--fs-11..20` 全部 `calc(2Xrpx * var(--fs-scale))`。

## 5. 尺寸

`--xf-size-header-h` 56、`row-h` 48、`control-h` 36、`toolbar-h` 44、`rail-w` 56、`panel-w` 260、`avatar` 24/32/40/56、`avatar-chat` 36。

桌面端头像：个人用真人照片圆形；群 / 组织方形（`radius-lg` 8px），内部 2×2 拼 4 个成员头像；系统账号方形品牌浅底 + 品牌铃铛/心形图标。没有照片的个人回退 `--xf-bg-hover` 中性底 + 深灰人像剪影，没有成员图的群才回退品牌浅底首字；整列头像不再出现 8 色块。

桌面端左栏选中态：整块 `--xf-brand` 品牌蓝底 + 图标和文字 `--xf-text-inverse`，不加白卡、不加阴影；未选中标签用 `--xf-text-regular`。设置齿轮固定左下角，图标视觉尺寸与 20px 线性菜单图标等重（实际 18px）。

桌面端通讯录：左栏只做目录（公司、全部成员、部门、群名），不再重复人员；中间是人员表格，右侧固定 300px 人员资料，窄于 1080 才收起资料。群组 tab 左栏选群，右侧只展示当前群，不再把同一组群卡片铺两遍。

桌面端工作台首屏：白卡 + 品牌主按钮，不用通栏品牌色大卡；打卡、统计、快捷入口都落在白/浅灰表面，品牌色只做动作与状态强调。

移动端头像与桌面一致：个人圆形真人照片，群 / 组织方形（`--xf-radius-sm` 4px）2×2 成员拼图，系统账号方形品牌浅底 + 品牌图标。没有照片的个人回退 `--xf-bg-hover` 中性底 + 深灰人像剪影；没有成员图的群才回退品牌浅底 + 群首字，不再按名字生成 8 色哈希底。

移动端底部导航：5 个常规 tab，不做中间悬浮大按钮；DING 用铃铛图标，激活态只给图标品牌色，文字用 `--xf-text-primary`，不用整条标签发蓝。

移动端工作台首屏：身份与打卡合并在一张白卡里，页面顶部不铺通栏品牌色；快捷 / 常用应用图标 40px、8px 圆角，底一律 `--xf-bg-chip`。

移动端筛选与分段控件：一条 `--xf-seg-track` 灰轨 + 白色激活段，段内 8px 圆角；不要四颗独立胶囊各自上色。主页面标题 18px（`--fs-18`），不写 20px。

桌面端会话筛选：与移动端同一套灰轨 + 白色激活段，文字全部中性，不再用蓝色文字或蓝色下划线表示当前项。

桌面端左栏身份：只保留顶部一个 32px 当前用户头像，下面用 32px 分隔线分栏；不再放品牌 logo，也不放重复的“我”入口。设置固定在左下角，和功能菜单隔一条弱分隔线；顶部头像只做身份，不再作为唯一设置入口。会话搜索固定在聊天列表顶部。

桌面端聊天行：名字单独一行；头像和气泡在下一行顶端严格对齐（钉钉/微信群聊结构），头像不能对着昵称。非己方昵称靠左、时间靠气泡右边缘，昵称 12px 500、时间 12px；己方时间与已读回执放气泡下方，用 `--xf-text-secondary`；系统提示只留一行弱化文字，不再套灰色胶囊。聊天头像加 1px 内描边，中性头像在白底上不糊边。

桌面端左栏会话项选中态：`--xf-brand-light` 浅底，名字 600；头像有照片/拼图时加 2px 品牌描边，没有照片才切成实心 `--xf-brand` + 白字；未选中项名字 500，不用描边、不用蓝色图钉，让当前会话成为唯一焦点。

桌面端会话项操作：静态图钉 / 免打扰 / 时间只在平时显示；悬浮或选中时由右上角可点按钮接管，并给按钮留位，群名不因重复图标和隐藏时间被截断。聊天顶栏动作全部中性灰，DING 不再单独用橙色。

桌面端聊天输入区：单行「+ / 输入框 / 表情 / 发送」，扩展工具收进「+」面板，不把一整排工具栏平铺在输入框上方。

桌面端聊天正文列：顶栏、消息流、输入区共用 `--dt-chat-w`（960px）居中，宽屏下左右留白对称；消息最大宽 860px，不把己方气泡甩到屏幕最右端。

桌面端消息时间轴：按 `sentAt` 自然日插入日期分隔（今天 / 昨天 / M月D日），跨天后第一条消息重新露头像与昵称，不沿用上一天的折叠；没有时间戳的 mock 消息统一按今天。

桌面端新消息与失败态：用户上翻读历史时新消息不抢滚动位置，底部浮出「N 条新消息」蓝色胶囊，点它或自己滑到底才算已读；发送失败的己方气泡必须给「重试」，不允许只留一行红字。

## 6. 消息气泡（四端一致，硬规范）

```
非己方：padding 10px 14px（移动 18rpx 24rpx）
        border-radius: 4px 12px 12px 12px   ← 左上（靠头像角）切到 4px
己方：  border-radius: 12px 4px 12px 12px   ← 右上（靠头像角）切到 4px
背景：  非己方 --xf-bg-card，己方 --xf-brand；阴影 --xf-shadow-1
最大宽：web 860px / 移动 78% 视口
正文：white-space: pre-wrap，长串 overflow-wrap: anywhere
```

对应 token：`--xf-radius-bubble`(12) + `--xf-radius-bubble-notch`(4)。

- 引用回复摘要块在气泡**上方**（不嵌进气泡内），浅底 `--xf-bg-soft`，圆角 `--xf-radius-md`。
- 图片消息：外层白色相框 3px、`--xf-radius-bubble` 12px，内图 `--xf-radius-lg` 8px；己方图片也不铺整块品牌蓝。
- 文件消息：卡片 `--xf-radius-bubble` 12px；类型图标统一 `--xf-brand-light` 底 + `--xf-brand` 扩展名，不再按 PDF/DOC/XLS 分红绿紫。
- 撤回态文案 `[消息已撤回]`、删除态 `[消息已删除]`，均用 `--xf-text-tertiary`，不显示气泡底色差异。
- 引用块中若原消息已删除/撤回，摘要必须遮蔽为 `[引用消息已删除]`，不得泄露原文。

## 7. 组件写法约束

1. 模板里禁止静态 `style="..."`；动态样式用 `:style` 绑定 token 变量。
2. 禁止 `:deep()` 穿透与 `!important`；组件库改主题只改其自身变量（Element Plus `--el-*`、TDesign `--td-*`）。
3. 同一动作全站只有一个名字（"保存"就是"保存"，不混"确定/提交/确认"）。
4. 五态齐全：空态、加载态、错误态、超长文本、超多数据。
5. 允许的三处例外（其余一律不许出现字面色值）：
   - `tokens.scss` 的令牌定义段本身，包括登录页深色皮肤的 `--hero-*`；
   - `color-mix()` 的混合基底 `#fff`，仅作白底，不作色相；
   - 需要在 canvas 里画图表时，用 `components/cssToken.ts` 运行时读令牌（`var()` 在 canvas 里是无效字符串）。
6. 浅底上的深色小字（警示红、告警橙、成功绿、紫标）不再各自写 `color-mix`，统一用 `--text-danger` / `--text-warn` / `--text-success` / `--text-violet` / `--text-brand-strong`。

## 8. 四端接入位置

| 工程 | 入口 | 加载链 |
| --- | --- | --- |
| xfim-web | `src/main.ts` | `global.css` → `@import './tokens.css'` → `@import './xfim-tokens.css'` |
| xfim-admin-ui | `src/main.ts` | `styles/tokens.scss`（`@use './xfim-tokens.css'`）+ `global.scss` `@use './tokens.scss'` |
| xfim-uniapp | `src/styles/global.scss` | 顶部 `@import './xfim-tokens.scss'`，作用域 `page, .xf-app`，暗色 `.xf-app--dark` 覆盖 `--xf-*` |
| prototype | `shared.css` / `dingtalk-h5.html` | CSS 顶部 `@import url('./xfim-tokens.css')` + 文件尾"统一色收口"块；html 加 `<link rel="stylesheet" href="xfim-tokens.css">` |

暗色模式：只覆盖 `--xf-*`（品牌/文本/背景/描边/状态色），不维护第二套变量名，历史别名自动跟随。

## 9. 验收

```powershell
# 四端构建
cd D:\MyCode\xfim\xfim-web    ; & ".\node_modules\.bin\vite.cmd" build
cd D:\MyCode\xfim\xfim-admin-ui; & ".\node_modules\.bin\vite.cmd" build
cd D:\MyCode\xfim\xfim-uniapp  ; & npm.cmd run build:h5
```

浏览器实测（必看，不只看构建通过）：

1. `getComputedStyle(document.documentElement).getPropertyValue('--xf-brand')` 应等于 `#1b7dff`。
2. 对方气泡 `border-radius` 应为 `4px 12px 12px`，己方为 `12px 4px 12px 12px`。
3. 桌面 1440 与手机 375 宽度各截一张，看过再交付。

## 10. 已踩过的坑

- 四端原本是四套命名、两套同名不同值（`--dt-brand` 曾为 `#277EFB` vs `#1b7dff`，`--dt-bg-panel` 在 web 是浅灰、在原型是纯白），所以真源另起 `--xf-*` 族名，存量名做别名，避免全站替换。
- 原型 `--dt-border-light` 与 `--xf-border` 同值，别名映射到 `--xf-border`，否则分隔线会变浅消失。
- 生成的 rpx 变量在 uni-app H5 构建中会被转成 `rem`（`--xf-radius-bubble: .75rem`），小程序端保持 `rpx`，两端都可用。
- SVG 的 `stroke="#fff"` 这类**表现属性**不认 CSS 变量，`stroke: var(--xf-*)` 必须写成 CSS 声明（`XIcon` 的 `color` 因此改成走 `:style`）。
- 图形图标的渐变底统一收在 `--grad-brand` / `-violet` / `-success` / `-warn` / `-danger` / `-neutral` / `-brand-logo`，页面里不再拼渐变端点。
- `!important` 压不住样式时，先看是不是层级没提到 `.table tbody tr.is-sel` 这种位置；靠 `!important` 顶上去的写法一律改掉。
- stylelint 只看 `customSyntax` 一份语法：只写 `postcss-html` 时 `.scss` 会被静默跳过（零报错不等于干净），必须给 `**/*.scss` 单配 `postcss-scss`。
- 唯一允许保留 `!important` 的地方是**覆盖 uni-app 内建 DOM 的行内样式**（`uni.showModal` / `uni.showToast` / `uni-input` 内部节点），且在 `global.scss` 里用 `stylelint-disable` 圈成明确的两块豁免区；新代码不许往这两块里加东西。
- 三端护栏用 `npm run guard:style`（`design/guard-style.mjs` + `design/style-baseline.json`），基线当前 0/0/0，只许降不许涨；涨了 CI 就红。
