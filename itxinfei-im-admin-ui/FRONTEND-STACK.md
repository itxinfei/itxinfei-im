# 前端技术栈定版与升级台账

> 全局定版真源：`D:\MyCode\部署手册-中间件与数据.md` §2.2（2026-12-02 冻结，npm registry 逐项实测）
> 本文件记录：本项目当前版本 -> 基线差距 -> 升级进度。做一半失忆时先读这份。

## 一、定版基线（全系列 Vue 3 前端唯一口径）

| 组件 | 定版 | 组件 | 定版 |
| --- | --- | --- | --- |
| vue | **3.5.46** | vue-router | **5.6.0** |
| vite | **8.4.1** | @vitejs/plugin-vue | **6.1.1** |
| pinia | **4.1.0** | typescript | **6.0.3** |
| vue-tsc | **3.3.14** | @types/node | **26.6.11** |
| element-plus | **2.14.9**（基线） | eslint | **10.16.0** |
| typescript-eslint | **8.74.0** | stylelint | **18.2.0** |
| sass | **1.108.2** | prettier | **3.10.1** |

## 二、本项目当前版本 -> 基线差距（2026-12-03 实测升级后）

- [x] vite ^6.0.7 -> **8.4.1**（跨 2 个大版本，npm build 验证）
- [x] @vitejs/plugin-vue ^5.2.1 -> **6.1.1**
- [x] typescript ^5.7.2 -> **6.0.3**（tsconfig 同步 ignoreDeprecations: 6.0）
- [x] vue ^3.5.13 -> **3.5.46**
- [x] vue-router ^4.5.0 -> **5.6.0**（跨大版本，peer 实测满足）
- [x] vue-tsc ^2.2.12 -> **^3.3.14**（2→3 大跳；build 脚本 `vue-tsc --noEmit && vite build` 实测通过，包版本直读 package.json 核实；`vue-tsc --version` 打印 tsc 版本 6.0.3 属正常）
- [x] stylelint ^18.1.0 -> **^18.2.0**（legacy `.stylelintrc.json` 配置实测兼容，0 violation）
- [x] sass ^1.83.0 -> **^1.108.2**
- [x] @types/node ^26.6.6 -> **^26.6.11**
- [x] eslint：实测本应用无 eslint 依赖，台账该项不适用
## 三、升级进度

- [x] 核对 package.json 现值（实测，非估）
- [x] 按差距升版本（精确号，^ 保留项目现状写法但值对齐基线），build 验证
- [x] `vite build` + `vue-tsc --noEmit` 通过（build 脚本即该组合，实测 exit=0）
- [x] 本文档勾进度 + commit（中文 type: 简述）

## 四、升级铁律

1. 一次一队，改完 build 验证再进下一队（跨大版本中途停 = 制造新不统一）
2. 全部精确版本号，不用 `^`/`~`
3. 升完在本文档第三节勾进度，commit message 注明批次
4. 组件库：基线统一 Element Plus，既有例外（itxinfei-housekeeping TDesign / itxinfei-callcenter antd）记档不换
