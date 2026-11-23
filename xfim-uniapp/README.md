# xfim-uniapp · 心飞IM 移动端 App

uni-app + Vue 3 + TypeScript 的移动端工程，一个工程出 Android / iOS App 与移动 H5。

**这个工程只做 App 端。** 管理后台（若依）和 PC 桌面端（Electron）都是独立工程，代码不混：

| 端 | 工程 | 说明 |
| --- | --- | --- |
| 移动 App / H5 | `xfim-uniapp`（本工程） | 本目录 |
| PC 桌面端 | `xfim-web` | Vue 3 + Vite + Electron 壳 |
| 管理后台 | 若依基座 | 待落地，独立工程 |

## 技术栈

- uni-app 3（`@dcloudio/uni-app` 3.0.0-alpha-5030720261117001）+ Vue 3.4
- Vite 5.2.8（`@dcloudio/vite-plugin-uni` 的 peer 版本固定 5.2.8，不要随意升）
- TypeScript，无 UI 组件库，样式全部自研

## 目录

```
src/
  pages.json              页面与导航配置（custom 导航，页面自绘头）
  manifest.json           打包配置（h5 router、app-plus 模块与权限）
  App.vue                 全局样式入口
  styles/global.scss      设计变量（唯一源）+ 全局基线
  components/
    XIcon.vue             24×24 描边图标组件
    icons.ts              图标 path 表（新增图标只改这里）
    XAvatar.vue           头像（FNV-1a 哈希取 8 色，同人恒同色）
    TabBar.vue            自绘底部导航（DING 中间凸起圆钮）
    XNav.vue              通用返回导航（无上一页时 reLaunch 回首页）
    XSwitch.vue           自绘开关（88×52rpx）
  pages/index/index.vue   主容器：消息 / 工作台 / DING / 通讯录 / 我的 五页
  pages/index/*Pane.vue   五个 tab 的页面实现
  pages/chat/chat.vue     聊天详情
  pages/profile/profile.vue     个人资料（?name= 取人）
  pages/settings/settings.vue   聊天设置（?id= 取会话，群聊多成员区）
  pages/search/search.vue       全局搜索（联系人 / 群组 / 聊天记录）
  pages/preferences/preferences.vue  设置（通知、隐私、通用、关于）
  mock/index.ts           会话、消息、组织架构、DING、应用、个人信息
```

设计基准：750rpx 设计稿（375pt），`1pt = 2rpx`。字号只用 22/24/26/28/30/34/40rpx 七档，间距只用 8/16/24/32/40/48/64rpx，颜色只从 `global.scss` 的 `--c-* / --t-* / --bg-*` 取，页面里不写死色值。

## 跑起来

```bash
npm install
npm run dev:h5      # http://127.0.0.1:5175
npm run build:h5    # 产物 dist/build/h5
npm run dev:app     # HBuilderX 或 App 真机/模拟器调试
npm run build:app   # 打 App 包（需 HBuilderX 云打包或本地原生 SDK）
```

## 已实现

- 消息：置顶/时间分组列表、全部/@我/未读/文件 筛选、@你 高亮、免打扰数字转灰、未读数（进会话后清零）
- 聊天：文本/图片/文件/待办/系统五类消息、气泡左右分栏、已读回执、加号面板 8 项、表情面板 45 个、消息长按（复制/转发/撤回/删除）、图片全屏预览、发送（Enter/按钮）、自动滚到底
- 工作台：蓝色渐变头 + 打卡卡（上下班切换）、快捷 4 项、常用应用 12 项、最近使用
- DING：收到的/发出的分段切换、状态标签（已确认/待确认）
- 通讯录：功能入口、组织架构 5 个部门可折叠（32 人）、成员手机号
- 我的：个人卡（VIP 标签）、设置分组、退出登录、版本号
- 个人资料：hero 大头像 + 在职/VIP 标签、6 行字段、共同群组、底部发消息 / 视频通话
- 聊天设置：群成员网格、群名称 / 群公告、免打扰 / 置顶 / 存通讯录开关、清空记录与退群二次确认
- 搜索：搜索历史 chips、最近会话、命中分三组（联系人 / 群组 / 聊天记录）、空态
- 设置：消息通知 / 隐私 / 通用 / 关于 四组，清除缓存有二次确认

页面跳转链路已全部接通：消息页搜索与加号 → 搜索；会话 → 聊天 → 右上更多 → 聊天设置；聊天头像 / 通讯录成员 / 搜索结果 → 个人资料；我的右上齿轮 → 设置。

## 聊天消息行布局（硬规范，改动前先读）

用户多次强调：**头像、昵称、气泡必须在一条视觉线上**。当前实现（对齐本地设计原型 `prototype/dingtalk-h5.html`，原型不入库）：

- 他人消息：昵称 + 时间独占气泡上方一行；头像向下跳过该行，**头像顶边 = 气泡顶边**；气泡左上尖角
- 自己消息：无昵称行，时间与已读状态在气泡下方，头像天然对齐；气泡右上尖角
- 系统消息：整行居中，无头像
- 三个尺寸联动定义在 `styles/global.scss`，**改一个必须三个一起改**：

```scss
--h-msg-srow: 40rpx;        /* 昵称行高 */
--sp-msg-srow-mb: 6rpx;     /* 昵称行与气泡间距 */
--h-msg-avatar-offset: 46rpx; /* 他人头像下移量 = 前两者之和 */
```

回归验收标准：逐条量 `头像.getBoundingClientRect().top` 与 `气泡.getBoundingClientRect().top`，差值必须为 0（实测 7 条全 0px）。

## 自动化测试（Playwright Test）

选型理由：要跑真浏览器、要模拟真机尺寸、要断言像素级真实值（`getBoundingClientRect` / `getComputedStyle`），还要能挂 CI。Playwright Test 三样都给，且本机已有 Chrome，用 `channel: 'chrome'` 免下载内核。Selenium 的驱动与等待不稳，一次性 Puppeteer 脚本没有断言、报告与失败回放。

```bash
npm run test:e2e           # 跑 dev 源码（自动起 5175，已有则复用）
npm run test:e2e:dist      # 先 build，再对 dist 产物跑同一套用例
npm run test:e2e:report    # 打开 HTML 报告（playwright-report/）
npm run test:e2e:ui        # 交互式调试
```

结构：

```
playwright.config.ts      390×844 / DPR2 / touch 的设备模拟；失败留截图与 trace
e2e/fixtures.ts           共享 fixture：open/tab/overflowX helper + 自动断言"零 console error"
e2e/01-shell.spec.ts      首屏、五 tab 切换、无横向溢出、tab 栏贴底
e2e/02-messages.spec.ts   筛选四档精确条数、未读/@我、行信息、进聊天、入口跳转
e2e/03-chat.spec.ts       消息行对齐、昵称行、系统消息、气泡圆角、发送、加号面板
e2e/04-contacts-work.spec.ts  通讯录折叠/成员/资料、工作台打卡、DING 切换
e2e/05-search.spec.ts     历史、三组命中、空态、结果跳转、清历史、取消
e2e/06-settings-profile.spec.ts 聊天设置开关/弹窗、资料字段、设置页
e2e/07-a11y.spec.ts       44pt 触控底线、输入栏不遮挡、品牌色对比度
e2e/08-chat-extras.spec.ts 表情面板、长按菜单、图片预览、未读清零
scripts/serve-dist.mjs    dist 静态服务（不要用 file:// 直开，module script 会被 CORS 拦）
scripts/e2e-dist.mjs      build + 对 dist 跑全套
```

断言原则（别退回弱测试）：条数写真实值（9/1/5/2）、尺寸写真实值（发送按钮 45.76px ≥ 44）、颜色写计算值（`rgb(27, 125, 255)`）、对齐写差值（≤ 0.5px）。每个用例结束都会断言本轮无任何 `pageerror` / `console error`。

当前基线：dev 53/53 通过、dist 产物 53/53 通过，单轮约 2.5 分钟。

已知项：`uni.showModal` 关闭时是宿主 `display:none`、DOM 保留，断言必须用"不可见"而不是"数量 0"。

## 未做

- 消息未接真实后端，全部走 `src/mock`
- 图片消息用渐变占位块，未接图床
- 语音、视频通话、表情面板未实现
- App 真机打包未在此环境验证（本机未装 HBuilderX / 原生 SDK）
